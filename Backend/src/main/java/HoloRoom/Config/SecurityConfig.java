package HoloRoom.Config;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import HoloRoom.Security.JwtFilter;

import java.util.List;

@Configuration
@EnableWebSecurity
public class SecurityConfig {

    @Autowired
    private JwtFilter jwtFilter;

    @Bean
    public BCryptPasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {

        http
            .cors(cors -> cors.configurationSource(corsConfigurationSource()))
            .csrf(csrf -> csrf.disable())

            .sessionManagement(session ->
                session.sessionCreationPolicy(SessionCreationPolicy.STATELESS)
            )

            .formLogin(form -> form.disable())
            .httpBasic(basic -> basic.disable())

            .authorizeHttpRequests(auth -> auth

                // =====================================
                // PUBLIC
                // =====================================
                .requestMatchers("/api/auth/session").authenticated()
                .requestMatchers("/api/auth/refresh").authenticated()
                .requestMatchers("/api/auth/**").permitAll()
                .requestMatchers("/api/products/get/**").permitAll()
                .requestMatchers("/api/reviews/all").permitAll()
                .requestMatchers("/api/uploads/**").permitAll()

                // User administration must never fall through to authenticated-only access.
                .requestMatchers(
                    "/api/users/get",
                    "/api/users/get/**",
                    "/api/users/create",
                    "/api/users/patch/**",
                    "/api/users/delete/**"
                ).hasRole("ADMIN")

                .requestMatchers("/api/users/getbyinfo/**").permitAll()
                .requestMatchers("/api/users/passwordcode/**").permitAll()
                .requestMatchers("/api/users/update/emailcode/**").permitAll()
                .requestMatchers("/api/discounts/active").permitAll()
                .requestMatchers("/api/users/update/email/**").permitAll()
                .requestMatchers("/api/users/update/password/**").permitAll()
                .requestMatchers(HttpMethod.GET, "/api/featured/**").permitAll()

                // EMAIL CODE APIs
                .requestMatchers("/api/users/send-code/**").hasAnyRole("USER","ADMIN","MARKETING_MANAGER", "PRODUCT_MANAGER")
                .requestMatchers("/api/users/verify-code/**").hasAnyRole("USER","ADMIN","MARKETING_MANAGER", "PRODUCT_MANAGER")
                .requestMatchers("/api/users/emailcode/**").hasAnyRole("USER","ADMIN","MARKETING_MANAGER", "PRODUCT_MANAGER")

                // =====================================
                // EVERYONE
                // =====================================
                //.requestMatchers("/api/users/get/{id}").hasAnyRole("USER","ADMIN")

                //ai
                .requestMatchers("/api/chat").permitAll()
                .requestMatchers("/api/chat/**").permitAll()

                // =====================================
                // USER UPDATES
                // =====================================
                .requestMatchers("/api/users/update/name/**").hasAnyRole("USER","ADMIN", "MARKETING_MANAGER", "PRODUCT_MANAGER")
                .requestMatchers("/api/users/update/shipping/**").hasAnyRole("USER","ADMIN", "MARKETING_MANAGER", "PRODUCT_MANAGER")
                .requestMatchers("/api/users/update/image/**").hasAnyRole("USER","ADMIN", "MARKETING_MANAGER", "PRODUCT_MANAGER")
                
                .requestMatchers("/api/cart/**").hasAnyRole("USER","ADMIN", "MARKETING_MANAGER", "PRODUCT_MANAGER")
                .requestMatchers("/api/cartitem/**").hasAnyRole("USER","ADMIN", "MARKETING_MANAGER", "PRODUCT_MANAGER")
                .requestMatchers("/api/orders/**").hasAnyRole("USER","ADMIN", "MARKETING_MANAGER", "PRODUCT_MANAGER")
                .requestMatchers("/api/reviews/**").hasAnyRole("USER","ADMIN", "MARKETING_MANAGER", "PRODUCT_MANAGER")
                .requestMatchers("/api/wishlist/**").hasAnyRole("USER","ADMIN", "MARKETING_MANAGER", "PRODUCT_MANAGER")
                .requestMatchers("/api/notifications/**").hasAnyRole("USER", "ADMIN", "MARKETING_MANAGER", "PRODUCT_MANAGER")

                .requestMatchers("/api/logs/create").authenticated()
                .requestMatchers("/api/logs/all", "/api/logs/user/**", "/api/logs/{id}", "/api/logs/delete/**")
                    .hasRole("ADMIN")

                // =====================================
                // PRODUCT MANAGER
                // =====================================
                .requestMatchers(HttpMethod.PUT, "/api/products/update-full/**")
                    .hasAnyAuthority("ADMIN", "PRODUCT_MANAGER", "ROLE_ADMIN", "ROLE_PRODUCT_MANAGER")
                .requestMatchers(HttpMethod.DELETE, "/api/products/delete/**")
                    .hasAnyAuthority("ADMIN", "PRODUCT_MANAGER", "ROLE_ADMIN", "ROLE_PRODUCT_MANAGER")
                .requestMatchers("/api/products/**")
                    .hasAnyAuthority("ADMIN", "PRODUCT_MANAGER", "ROLE_ADMIN", "ROLE_PRODUCT_MANAGER")
                .requestMatchers("/api/categories/**")
                    .hasAnyRole("PRODUCT_MANAGER", "ADMIN")

                // =====================================
                // MARKETING MANAGER
                // =====================================
                .requestMatchers("/api/marketing/**")
                    .hasAnyRole("MARKETING_MANAGER", "ADMIN")
                .requestMatchers("/api/discounts/**")
                    .hasAnyRole("MARKETING_MANAGER", "ADMIN")
                .requestMatchers("/api/featured/**")
                    .hasAnyRole("MARKETING_MANAGER", "ADMIN")


                // =====================================
                // Customer SUPPORT
                // =====================================
                .requestMatchers("/api/support/messages/**")
                    .hasAnyRole("USER", "SUPPORT_MANAGER", "ADMIN", "MARKETING_MANAGER", "PRODUCT_MANAGER")

                // =====================================
                // Orders MANAGER
                // ========================================
                .requestMatchers("/api/orders/getall",
                            "/api/orders/update/status/**",
                            "/api/orders/cancel/**")
                .hasAnyRole("ADMIN", "ORDERS_MANAGER")  

                // =====================================
                // chargily
                // =====================================
                .requestMatchers("/api/payment/chargily/webhook").permitAll()
                .requestMatchers("/api/payment/chargily/create")
                    .hasAnyRole("USER", "ADMIN", "SUPPORT_MANAGER", "MARKETING_MANAGER", "PRODUCT_MANAGER") 

                // =====================================
                // FALLBACK
                // =====================================
                .anyRequest().authenticated()
            )

            .addFilterBefore(jwtFilter, UsernamePasswordAuthenticationFilter.class);

        return http.build();
    }

    @Bean
public CorsConfigurationSource corsConfigurationSource() {

    CorsConfiguration config = new CorsConfiguration();

    config.setAllowedOrigins(List.of(
        "http://localhost:5173",
        "https://holoroom-ar.vercel.app",
        "https://holoroom-front.vercel.app"
    ));

    config.setAllowedOriginPatterns(List.of("*"));

    config.setAllowedMethods(List.of(
        "GET", "POST", "PUT", "DELETE", "OPTIONS", "PATCH"
    ));

    config.setAllowedHeaders(List.of("*"));

    config.setExposedHeaders(List.of("*"));

    config.setAllowCredentials(true);

    UrlBasedCorsConfigurationSource source =
        new UrlBasedCorsConfigurationSource();

    source.registerCorsConfiguration("/**", config);

    return source;
}
}