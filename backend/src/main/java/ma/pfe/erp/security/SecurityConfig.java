package ma.pfe.erp.security;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.util.List;

@Configuration
@EnableWebSecurity
@EnableConfigurationProperties(AppCorsProperties.class)
public class SecurityConfig {
    @Bean
    SecurityFilterChain securityFilterChain(HttpSecurity http,
                                            AuthTokenFilter authTokenFilter,
                                            CorsConfigurationSource corsConfigurationSource) throws Exception {
        return http
                .csrf(csrf -> csrf.disable())
                .cors(cors -> cors.configurationSource(corsConfigurationSource))
                .httpBasic(httpBasic -> httpBasic.disable())
                .formLogin(form -> form.disable())
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .exceptionHandling(exceptions -> exceptions.authenticationEntryPoint((request, response, ex) -> {
                    response.setStatus(401);
                    response.setContentType(MediaType.APPLICATION_JSON_VALUE);
                    response.getWriter().write("""
                            {"message":"Authentification requise","path":"%s"}
                            """.formatted(request.getRequestURI()));
                }))
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers("/api/v1/auth/login", "/api/v1/auth/register", "/api/v1/auth/forgot-password", "/api/v1/auth/reset-password", "/api/v1/system/health", "/swagger-ui.html", "/swagger-ui/**", "/v3/api-docs/**").permitAll()
                        .requestMatchers(HttpMethod.OPTIONS, "/**").permitAll()
                        .requestMatchers(HttpMethod.GET,"/api/v1/audit/**").hasAuthority("AUDIT_VIEW")
                        .requestMatchers(HttpMethod.GET,"/api/v1/admin/**").hasAnyAuthority("USERS_VIEW","USERS_MANAGE")
                        .requestMatchers("/api/v1/admin/**").hasAuthority("USERS_MANAGE")
                        .requestMatchers("/api/v1/pages/users").hasAuthority("USERS_VIEW")
                        .requestMatchers("/api/v1/pages/payments").hasAuthority("FINANCE_VIEW")
                        .requestMatchers("/api/v1/pages/clients").hasAuthority("CLIENTS_VIEW")
                        .requestMatchers("/api/v1/pages/sales").hasAuthority("SALES_VIEW")
                        .requestMatchers("/api/v1/pages/suppliers").hasAuthority("SUPPLIERS_VIEW")
                        .requestMatchers("/api/v1/pages/purchases").hasAuthority("PURCHASES_VIEW")
                        .requestMatchers("/api/v1/pages/movements").hasAuthority("MOVEMENTS_VIEW")
                        .requestMatchers("/api/v1/pages/warehouses").hasAuthority("WAREHOUSES_VIEW")
                        .requestMatchers("/api/v1/pages/alerts").hasAuthority("STOCK_VIEW")
                        .requestMatchers("/api/v1/pages/products").hasAuthority("PRODUCTS_VIEW")
                        .requestMatchers("/api/v1/pages/shipments").hasAuthority("SHIPMENTS_VIEW")
                        .requestMatchers(HttpMethod.POST, "/api/v1/media/client/**").hasAuthority("CLIENTS_MANAGE")
                        .requestMatchers(HttpMethod.POST, "/api/v1/media/supplier/**").hasAuthority("SUPPLIERS_MANAGE")
                        .requestMatchers(HttpMethod.GET, "/api/v1/users/active").hasAuthority("MOVEMENTS_MANAGE")
                        .requestMatchers("/api/v1/dashboard").hasAuthority("DASHBOARD_VIEW")
                        .requestMatchers("/api/v1/ai/**").hasAuthority("AI_USE")
                        .requestMatchers(HttpMethod.GET, "/api/v1/catalog/categories").hasAnyAuthority("CATEGORIES_VIEW","STOCK_VIEW")
                        .requestMatchers(HttpMethod.GET, "/api/v1/catalog/referentials").hasAnyAuthority("CATEGORIES_VIEW","PRODUCTS_VIEW")
                        .requestMatchers(HttpMethod.GET, "/api/v1/catalog/products").hasAnyAuthority("PRODUCTS_VIEW","MOVEMENTS_MANAGE","SALES_MANAGE","PURCHASES_MANAGE")
                        .requestMatchers("/api/v1/catalog/categories/**", "/api/v1/catalog/categories").hasAuthority("CATEGORIES_MANAGE")
                        .requestMatchers("/api/v1/catalog/products/**", "/api/v1/catalog/products").hasAuthority("PRODUCTS_MANAGE")
                        .requestMatchers(HttpMethod.GET, "/api/v1/partners/clients", "/api/v1/partners/clients/**").hasAnyAuthority("CLIENTS_VIEW","SALES_MANAGE")
                        .requestMatchers("/api/v1/partners/clients", "/api/v1/partners/clients/**").hasAuthority("CLIENTS_MANAGE")
                        .requestMatchers(HttpMethod.GET, "/api/v1/partners/suppliers", "/api/v1/partners/suppliers/**").hasAnyAuthority("SUPPLIERS_VIEW","PRODUCTS_VIEW","PURCHASES_MANAGE")
                        .requestMatchers("/api/v1/partners/suppliers", "/api/v1/partners/suppliers/**").hasAuthority("SUPPLIERS_MANAGE")
                        .requestMatchers(HttpMethod.GET,"/api/v1/sales/**", "/api/v1/sales").hasAuthority("SALES_VIEW")
                        .requestMatchers("/api/v1/sales/**", "/api/v1/sales").hasAuthority("SALES_MANAGE")
                        .requestMatchers(HttpMethod.GET, "/api/v1/purchases/**", "/api/v1/purchases").hasAuthority("PURCHASES_VIEW")
                        .requestMatchers("/api/v1/purchases/**", "/api/v1/purchases").hasAuthority("PURCHASES_MANAGE")
                        .requestMatchers(HttpMethod.GET,"/api/v1/inventory/alerts").hasAuthority("STOCK_VIEW")
                        .requestMatchers(HttpMethod.GET,"/api/v1/inventory/movements").hasAuthority("MOVEMENTS_VIEW")
                        .requestMatchers(HttpMethod.GET,"/api/v1/inventory/warehouses", "/api/v1/inventory/warehouses/**").hasAnyAuthority("WAREHOUSES_VIEW","MOVEMENTS_VIEW","MOVEMENTS_MANAGE","SALES_MANAGE","PURCHASES_MANAGE")
                        .requestMatchers("/api/v1/inventory/movements/**", "/api/v1/inventory/movements").hasAuthority("MOVEMENTS_MANAGE")
                        .requestMatchers("/api/v1/inventory/warehouses/**", "/api/v1/inventory/warehouses").hasAuthority("WAREHOUSES_MANAGE")
                        .requestMatchers(HttpMethod.GET,"/api/v1/finance/**").hasAuthority("FINANCE_VIEW")
                        .requestMatchers("/api/v1/finance/**").hasAuthority("FINANCE_MANAGE")
                        .requestMatchers(HttpMethod.GET,"/api/v1/import-export/**").hasAuthority("SHIPMENTS_VIEW")
                        .requestMatchers("/api/v1/import-export/**").hasAuthority("SHIPMENTS_MANAGE")
                        .requestMatchers(HttpMethod.GET, "/api/v1/reports/stock.*").hasAuthority("STOCK_EXPORT")
                        .requestMatchers(HttpMethod.GET, "/api/v1/reports/sales.*").hasAuthority("SALES_EXPORT")
                        .requestMatchers(HttpMethod.GET, "/api/v1/reports/purchases.*").hasAuthority("PURCHASES_EXPORT")
                        .requestMatchers(HttpMethod.GET, "/api/v1/reports/payments.*").hasAuthority("FINANCE_EXPORT")
                        .requestMatchers(HttpMethod.GET, "/api/v1/reports/audit.*").hasAuthority("AUDIT_EXPORT")
                        .requestMatchers(HttpMethod.GET, "/api/v1/reports/documents/sale/**").hasAuthority("SALES_EXPORT")
                        .requestMatchers(HttpMethod.GET, "/api/v1/reports/documents/purchase/**", "/api/v1/reports/documents/supplier/**").hasAuthority("PURCHASES_EXPORT")
                        .requestMatchers(HttpMethod.GET, "/api/v1/reports/documents/client/**").hasAuthority("SALES_EXPORT")
                        .anyRequest().authenticated())
                .addFilterBefore(authTokenFilter, UsernamePasswordAuthenticationFilter.class)
                .build();
    }

    @Bean
    CorsConfigurationSource corsConfigurationSource(AppCorsProperties properties) {
        var config = new CorsConfiguration();
        if (!properties.getAllowedOrigins().isEmpty()) {
            config.setAllowedOrigins(properties.getAllowedOrigins());
        } else {
            config.setAllowedOriginPatterns(properties.getAllowedOriginPatterns());
        }
        config.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
        config.setAllowedHeaders(List.of("*"));
        config.setExposedHeaders(List.of(HttpHeaders.CONTENT_DISPOSITION));
        config.setAllowCredentials(true);
        var source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", config);
        return source;
    }

    @Bean
    PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    UserDetailsService userDetailsService() {
        return username -> {
            throw new UsernameNotFoundException(username);
        };
    }
}
