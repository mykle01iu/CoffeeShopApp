package com.coffeeshop.backend.security;

import com.coffeeshop.backend.entity.User;
import com.coffeeshop.backend.repository.UserRepository;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.http.HttpStatus;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;

@Component
public class JwtAuthFilter extends OncePerRequestFilter {

    private static final Logger logger = LoggerFactory.getLogger(JwtAuthFilter.class);

    private final JwtService jwtService;
    private final UserRepository userRepository;
    private final ApiErrorResponseWriter apiErrorResponseWriter;

    public JwtAuthFilter(JwtService jwtService,
                         UserRepository userRepository,
                         ApiErrorResponseWriter apiErrorResponseWriter) {
        this.jwtService = jwtService;
        this.userRepository = userRepository;
        this.apiErrorResponseWriter = apiErrorResponseWriter;
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain)
            throws ServletException, IOException {

        String authHeader = request.getHeader("Authorization");

        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            filterChain.doFilter(request, response);
            return;
        }

        String token = authHeader.substring(7);

        boolean validToken;
        try {
            validToken = jwtService.isTokenValid(token);
        } catch (Exception ex) {
            logger.error("JWT validation failed because of a server error", ex);
            apiErrorResponseWriter.write(request, response,
                    HttpStatus.INTERNAL_SERVER_ERROR,
                    "Loi he thong. Vui long thu lai sau.");
            return;
        }

        if (!validToken) {
            filterChain.doFilter(request, response);
            return;
        }

        try {
            String email = jwtService.extractEmail(token);

            if (email != null && !email.isBlank()
                    && SecurityContextHolder.getContext().getAuthentication() == null) {
                User user = userRepository.findByEmail(email).orElse(null);

                if (user != null && !Boolean.FALSE.equals(user.getEnabled())
                        && jwtService.extractSecurityVersion(token) == (user.getSecurityVersion() == null ? 0 : user.getSecurityVersion())) {
                    SimpleGrantedAuthority authority =
                            new SimpleGrantedAuthority(
                                    "ROLE_" + user.getRole().name()
                            );

                    UsernamePasswordAuthenticationToken authentication =
                            new UsernamePasswordAuthenticationToken(
                                    user.getEmail(),
                                    null,
                                    List.of(authority)
                            );

                    SecurityContextHolder
                            .getContext()
                            .setAuthentication(authentication);
                }
            }
        } catch (Exception ex) {
            logger.error("JWT authentication failed because of a server error", ex);
            apiErrorResponseWriter.write(request, response,
                    HttpStatus.INTERNAL_SERVER_ERROR,
                    "Loi he thong. Vui long thu lai sau.");
            return;
        }

        filterChain.doFilter(request, response);
    }
}
