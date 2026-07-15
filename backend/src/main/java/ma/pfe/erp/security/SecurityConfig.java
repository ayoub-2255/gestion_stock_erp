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
                        .requestMatchers("/api/v1/auth/**", "/api/v1/system/health", "/swagger-ui.html", "/swagger-ui/**", "/v3/api-docs/**").permitAll()
                        .requestMatchers(HttpMethod.OPTIONS, "/**").permitAll()
                        .requestMatchers("/api/v1/audit/**").hasAuthority("ADMINISTRATEUR")
                        .requestMatchers("/api/v1/admin/**").hasAuthority("ADMINISTRATEUR")
                        .requestMatchers("/api/v1/pages/users", "/api/v1/pages/payments").hasAuthority("ADMINISTRATEUR")
                        .requestMatchers("/api/v1/pages/clients", "/api/v1/pages/sales").hasAnyAuthority("ADMINISTRATEUR", "COMMERCIAL")
                        .requestMatchers("/api/v1/pages/suppliers", "/api/v1/pages/purchases", "/api/v1/pages/movements", "/api/v1/pages/warehouses", "/api/v1/pages/alerts").hasAnyAuthority("ADMINISTRATEUR", "RESPONSABLE_STOCK")
                        .requestMatchers("/api/v1/pages/products").hasAnyAuthority("ADMINISTRATEUR", "COMMERCIAL", "RESPONSABLE_STOCK")
                        .requestMatchers("/api/v1/pages/shipments").hasAuthority("ADMINISTRATEUR")
                        .requestMatchers(HttpMethod.POST, "/api/v1/media/client/**").hasAnyAuthority("ADMINISTRATEUR", "COMMERCIAL")
                        .requestMatchers(HttpMethod.POST, "/api/v1/media/supplier/**").hasAnyAuthority("ADMINISTRATEUR", "RESPONSABLE_STOCK")
                        .requestMatchers(HttpMethod.GET, "/api/v1/users/active").hasAnyAuthority("ADMINISTRATEUR", "RESPONSABLE_STOCK")
                        .requestMatchers("/api/v1/dashboard", "/api/v1/ai/**").hasAnyAuthority("ADMINISTRATEUR", "COMMERCIAL", "RESPONSABLE_STOCK")
                        .requestMatchers(HttpMethod.GET, "/api/v1/catalog/**").hasAnyAuthority("ADMINISTRATEUR", "COMMERCIAL", "RESPONSABLE_STOCK")
                        .requestMatchers("/api/v1/catalog/**").hasAnyAuthority("ADMINISTRATEUR", "RESPONSABLE_STOCK")
                        .requestMatchers(HttpMethod.GET, "/api/v1/partners/clients").hasAnyAuthority("ADMINISTRATEUR", "COMMERCIAL")
                        .requestMatchers("/api/v1/partners/clients", "/api/v1/partners/clients/**").hasAnyAuthority("ADMINISTRATEUR", "COMMERCIAL")
                        .requestMatchers(HttpMethod.GET, "/api/v1/partners/suppliers").hasAnyAuthority("ADMINISTRATEUR", "RESPONSABLE_STOCK")
                        .requestMatchers("/api/v1/partners/suppliers", "/api/v1/partners/suppliers/**").hasAnyAuthority("ADMINISTRATEUR", "RESPONSABLE_STOCK")
                        .requestMatchers("/api/v1/sales/**", "/api/v1/sales").hasAnyAuthority("ADMINISTRATEUR", "COMMERCIAL")
                        .requestMatchers(HttpMethod.GET, "/api/v1/purchases/**", "/api/v1/purchases").hasAnyAuthority("ADMINISTRATEUR", "RESPONSABLE_STOCK")
                        .requestMatchers("/api/v1/purchases/**", "/api/v1/purchases").hasAuthority("ADMINISTRATEUR")
                        .requestMatchers("/api/v1/inventory/**").hasAnyAuthority("ADMINISTRATEUR", "RESPONSABLE_STOCK")
                        .requestMatchers("/api/v1/finance/**").hasAuthority("ADMINISTRATEUR")
                        .requestMatchers("/api/v1/import-export/**").hasAuthority("ADMINISTRATEUR")
                        .requestMatchers(HttpMethod.GET, "/api/v1/reports/stock.*").hasAnyAuthority("ADMINISTRATEUR", "RESPONSABLE_STOCK")
                        .requestMatchers(HttpMethod.GET, "/api/v1/reports/sales.*").hasAnyAuthority("ADMINISTRATEUR", "COMMERCIAL")
                        .requestMatchers(HttpMethod.GET, "/api/v1/reports/purchases.*", "/api/v1/reports/payments.*").hasAuthority("ADMINISTRATEUR")
                        .requestMatchers(HttpMethod.GET, "/api/v1/reports/documents/sale/**").hasAnyAuthority("ADMINISTRATEUR", "COMMERCIAL")
                        .requestMatchers(HttpMethod.GET, "/api/v1/reports/documents/purchase/**", "/api/v1/reports/documents/supplier/**").hasAnyAuthority("ADMINISTRATEUR", "RESPONSABLE_STOCK")
                        .requestMatchers(HttpMethod.GET, "/api/v1/reports/documents/client/**").hasAnyAuthority("ADMINISTRATEUR", "COMMERCIAL")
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
