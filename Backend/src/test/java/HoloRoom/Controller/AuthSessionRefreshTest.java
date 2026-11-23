package HoloRoom.Controller;

import HoloRoom.Config.SecurityConfig;
import HoloRoom.Security.JwtFilter;
import HoloRoom.Security.JwtUtil;
import HoloRoom.Service.UserService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(AuthController.class)
@Import({SecurityConfig.class, JwtFilter.class})
class AuthSessionRefreshTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private UserService userService;

    @MockitoBean
    private JwtUtil jwtUtil;

    @Test
    void authenticatedUserCanRefreshTheirSessionToken() throws Exception {
        when(userService.refreshSessionToken("admin")).thenReturn("renewed-token");

        mockMvc.perform(post("/api/auth/refresh").with(user("admin").roles("ADMIN")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").value("renewed-token"));

        verify(userService).refreshSessionToken("admin");
    }

    @Test
    void anonymousUserCannotRefreshASessionToken() throws Exception {
        mockMvc.perform(post("/api/auth/refresh"))
                .andExpect(status().is4xxClientError());
    }
}
