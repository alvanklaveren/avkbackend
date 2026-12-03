package com.alvanklaveren.security;

import io.jsonwebtoken.JwtException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.GenericFilterBean;

import jakarta.servlet.*;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;

public class JWTAuthorizationFilter extends GenericFilterBean {

    @Override
    public void doFilter(ServletRequest request, ServletResponse response,
                         FilterChain filterChain)
            throws IOException, ServletException {

        HttpServletRequest httpRequest = (HttpServletRequest) request;
        HttpServletResponse httpResponse = (HttpServletResponse) response;

        // Do not check for a JWT on the login endpoint
        if (httpRequest.getRequestURI().equals("/backend/login")) {
            filterChain.doFilter(request, response);
            return;
        }

        try {
            Authentication authentication =
                    TokenAuthenticationService.getAuthentication(
                            httpRequest, httpResponse);

            if (authentication != null) {
                SecurityContextHolder.getContext()
                        .setAuthentication(authentication);
            }
        } catch (JwtException ejwt) {
            httpResponse.sendError(
                    HttpServletResponse.SC_UNAUTHORIZED,
                    ejwt.getMessage()
            );
            return;
        }

        filterChain.doFilter(request, response);
    }
}