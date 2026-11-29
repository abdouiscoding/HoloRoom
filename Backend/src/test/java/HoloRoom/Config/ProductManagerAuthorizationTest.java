package HoloRoom.Config;

import HoloRoom.Controller.ProductsController;
import HoloRoom.Repository.PCategoriesRepository;
import HoloRoom.Repository.PImagesRepository;
import HoloRoom.Repository.PSizeColorStockRepository;
import HoloRoom.Security.JwtFilter;
import HoloRoom.Security.JwtUtil;
import HoloRoom.Service.FeaturedProductsService;
import HoloRoom.Service.PCartItemService;
import HoloRoom.Service.PReviewsService;
import HoloRoom.Service.PWishlistService;
import HoloRoom.Service.ProductsService;
import HoloRoom.Service.SupabaseStorageService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(ProductsController.class)
@Import({SecurityConfig.class, JwtFilter.class})
class ProductManagerAuthorizationTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ProductsService productsService;

    @MockitoBean
    private PImagesRepository imagesRepository;

    @MockitoBean
    private PSizeColorStockRepository sizeColorRepository;

    @MockitoBean
    private PCategoriesRepository categoriesRepository;

    @MockitoBean
    private PCartItemService cartItemService;

    @MockitoBean
    private PWishlistService wishlistService;

    @MockitoBean
    private PReviewsService reviewsService;

    @MockitoBean
    private FeaturedProductsService featuredService;

    @MockitoBean
    private SupabaseStorageService supabaseStorageService;

    @MockitoBean
    private JwtUtil jwtUtil;

    @Test
    void adminAuthorityCanReachProductUpdateAndDeleteRoutes() throws Exception {
        var admin = user("admin").authorities(new SimpleGrantedAuthority("ADMIN"));

        mockMvc.perform(put("/api/products/update-full/6")
                        .with(admin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isNotFound());

        mockMvc.perform(delete("/api/products/delete/50").with(admin))
                .andExpect(status().isNotFound());
    }

    @Test
    void regularUsersCannotUpdateOrDeleteProducts() throws Exception {
        mockMvc.perform(put("/api/products/update-full/6")
                        .with(user("customer").roles("USER"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isForbidden());

        mockMvc.perform(delete("/api/products/delete/50")
                        .with(user("customer").roles("USER")))
                .andExpect(status().isForbidden());
    }
}
