package com.civicissue.config;

import com.civicissue.Service.CustomUserDetailsService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
@EnableWebSecurity
@EnableMethodSecurity(prePostEnabled = true)
public class SecurityConfig {

    @Autowired
    private CustomUserDetailsService userDetailsService;

    @Autowired
    private CustomAuthenticationSuccessHandler successHandler;

    @Autowired
    private CustomAccessDeniedHandler accessDeniedHandler;

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public DaoAuthenticationProvider authenticationProvider() {
        DaoAuthenticationProvider authProvider = new DaoAuthenticationProvider();
        authProvider.setUserDetailsService(userDetailsService);
        authProvider.setPasswordEncoder(passwordEncoder());
        return authProvider;
    }

    @Bean
    public AuthenticationManager authenticationManager(AuthenticationConfiguration authConfig) throws Exception {
        return authConfig.getAuthenticationManager();
    }

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http
                .authenticationProvider(authenticationProvider())
                .authorizeHttpRequests(authz -> authz
                        // Public static resources - No authentication required
                        .requestMatchers(
                                "/",
                                "/login",
                                "/register.html",
                                "/login.html",
                                "/public-dashboard",
                                "/public-dashboard.html",
                                "/static/**",
                                "/uploads/**",
                                "/css/**",
                                "/js/**",
                                "/images/**",
                                "/style.css",
                                "/script.js"
                        ).permitAll()
                        
                        // Public API endpoints - Registration and viewing only
                        .requestMatchers(HttpMethod.POST, "/api/users/register").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/issues").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/issues/{id}").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/issues/nearby").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/comments/issue/**").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/comments/{id}").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/votes/issue/{id}").permitAll()
                        
                        // Municipal staff panel and API access (MUST come BEFORE /api/admin/**)
                        .requestMatchers("/municipal-panel", "/municipal-panel.html").hasAnyRole("ADMIN", "MUNICIPAL")
                        .requestMatchers(HttpMethod.GET, "/api/admin/issues").hasAnyRole("ADMIN", "MUNICIPAL")
                        .requestMatchers(HttpMethod.PUT, "/api/admin/issues/*/status").hasAnyRole("ADMIN", "MUNICIPAL")
                        .requestMatchers(HttpMethod.PUT, "/api/admin/issues/*/assign").hasAnyRole("ADMIN", "MUNICIPAL")
                        .requestMatchers(HttpMethod.PUT, "/api/admin/issues/**").hasAnyRole("ADMIN", "MUNICIPAL")
                        .requestMatchers(HttpMethod.PUT, "/api/issues/**").hasAnyRole("ADMIN", "MUNICIPAL")
                        
                        // Admin-only endpoints (general rule - MUST come AFTER specific municipal rules)
                        .requestMatchers("/api/admin/**").hasRole("ADMIN")
                        .requestMatchers("/admin-panel", "/admin-panel.html").hasRole("ADMIN")
                        
                        // Authenticated user endpoints - All other API operations
                        .requestMatchers("/api/users/**").authenticated()
                        .requestMatchers(HttpMethod.POST, "/api/issues").authenticated()
                        .requestMatchers(HttpMethod.DELETE, "/api/issues/**").authenticated()
                        .requestMatchers(HttpMethod.POST, "/api/comments").authenticated()
                        .requestMatchers(HttpMethod.DELETE, "/api/comments/**").authenticated()
                        .requestMatchers(HttpMethod.POST, "/api/votes").authenticated()
                        .requestMatchers(HttpMethod.DELETE, "/api/votes/**").authenticated()
                        .requestMatchers("/api/notifications/**").authenticated()
                        
                            // Protected HTML pages (require authentication)
                            .requestMatchers("/dashboard", "/dashboard.html").authenticated()
                            .requestMatchers("/report-issue", "/report-issue.html").authenticated()
                            .requestMatchers("/issue-details", "/issue-details.html").authenticated()
                            .requestMatchers("/profile", "/profile.html").authenticated()
                        
                        // All other requests require authentication
                        .anyRequest().authenticated()
                )
                .exceptionHandling(exceptions -> exceptions
                        .accessDeniedHandler(accessDeniedHandler)
                )
                .formLogin(form -> form
                        .loginPage("/login.html")
                        .loginProcessingUrl("/api/users/login")
                        .usernameParameter("email")
                        .passwordParameter("password")
                        .successHandler(successHandler)
                        .failureUrl("/login.html?error=true")
                        .permitAll()
                )
                .logout(logout -> logout
                        .logoutUrl("/logout")
                        .logoutSuccessUrl("/login.html?logout=true")
                        .permitAll()
                        .deleteCookies("JSESSIONID")
                )
                .csrf(csrf -> csrf
                        // Disable CSRF for API endpoints (REST API)
                        .ignoringRequestMatchers(
                                "/api/**",
                                "/uploads/**"
                        )
                )
                // Allow iframe for same origin (if needed)
                .headers(headers -> headers
                        .frameOptions().sameOrigin()
                );

        return http.build();
    }
}