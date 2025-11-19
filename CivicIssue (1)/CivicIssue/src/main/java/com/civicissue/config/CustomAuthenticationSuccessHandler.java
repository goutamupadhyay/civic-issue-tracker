package com.civicissue.config;

import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;
import org.springframework.stereotype.Component;

import java.io.IOException;

@Component
public class CustomAuthenticationSuccessHandler implements AuthenticationSuccessHandler {

    @Override
    public void onAuthenticationSuccess(HttpServletRequest request, 
                                       HttpServletResponse response,
                                       Authentication authentication) throws IOException, ServletException {
        
        // Check user role and redirect accordingly
        if (authentication.getAuthorities().contains(new SimpleGrantedAuthority("ROLE_ADMIN"))) {
            // Admin users go to admin panel
            response.sendRedirect("/admin-panel.html");
        } else if (authentication.getAuthorities().contains(new SimpleGrantedAuthority("ROLE_MUNICIPAL"))) {
            // Municipal staff go to municipal panel
            response.sendRedirect("/municipal-panel.html");
        } else {
            // Regular users go to dashboard
            response.sendRedirect("/dashboard.html");
        }
    }
}

