package ru.itmo.web;

import jakarta.inject.Inject;
import jakarta.servlet.*;
import jakarta.servlet.annotation.WebFilter;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import ru.itmo.model.User;
import ru.itmo.service.UserService;

import java.io.IOException;
import java.util.Base64;

@WebFilter(urlPatterns = "/api/*")
public class AuthenticationFilter implements Filter {

    @Inject
    private UserService userService;

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        HttpServletRequest httpRequest = (HttpServletRequest) request;
        HttpServletResponse httpResponse = (HttpServletResponse) response;

        // Get Authorization header
        String authHeader = httpRequest.getHeader("Authorization");
        
        if (authHeader != null && authHeader.startsWith("Bearer ")) {
            try {
                String credentials = new String(Base64.getDecoder().decode(authHeader.substring(7)));
                String[] parts = credentials.split(":");
                
                if (parts.length == 2) {
                    String username = parts[0];
                    String password = parts[1];
                    
                    try {
                        User user = userService.authenticate(username, password);
                        httpRequest.setAttribute("currentUser", user);
                    } catch (Exception e) {
                        httpResponse.setStatus(401);
                        httpResponse.setContentType("application/json");
                        httpResponse.getWriter().write("{\"error\":\"Ошибка аутентификации\"}");
                        return;
                    }
                }
            } catch (Exception e) {
                httpResponse.setStatus(401);
                httpResponse.setContentType("application/json");
                httpResponse.getWriter().write("{\"error\":\"Неверный формат авторизации\"}");
                return;
            }
        }

        // For testing: allow requests with username header
        String usernameParam = httpRequest.getHeader("X-Username");
        if (usernameParam != null) {
            try {
                User user = userService.findByUsername(usernameParam);
                if (user != null) {
                    httpRequest.setAttribute("currentUser", user);
                }
            } catch (Exception e) {
                // Continue without user
            }
        }

        chain.doFilter(request, response);
    }

    @Override
    public void init(FilterConfig config) throws ServletException {
    }

    @Override
    public void destroy() {
    }
}
