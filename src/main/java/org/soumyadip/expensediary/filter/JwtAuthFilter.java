package org.soumyadip.expensediary.filter;

import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.JwtException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.jspecify.annotations.NonNull;
import org.soumyadip.expensediary.dto.ApiMessage;
import org.soumyadip.expensediary.dto.ApiResponse;
import org.soumyadip.expensediary.service.ExpiredAccessTokenService;
import org.soumyadip.expensediary.service.ImplementedUserDetailsService;
import org.soumyadip.expensediary.util.JWTutil;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import tools.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.time.Instant;

@Slf4j
@Component
@RequiredArgsConstructor
public class JwtAuthFilter extends OncePerRequestFilter {

    private final JWTutil jwtutil;
    private final ImplementedUserDetailsService userDetailsService;
    private final ExpiredAccessTokenService expiredAccessTokenService;
    private final ObjectMapper objectMapper;

    private void errorResponse(HttpServletResponse response, String message) throws IOException {
        response.setStatus(HttpStatus.UNAUTHORIZED.value());
        response.setContentType("application/json");

        objectMapper.writeValue(
                response.getOutputStream(),
                new ApiResponse(
                        false,
                        new ApiMessage(message),
                        HttpStatus.UNAUTHORIZED.value(),
                        Instant.now()
                )
        );
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) throws ServletException {
        return request.getRequestURI().startsWith("/api/v1/auth/");
    }

    @Override
    protected void doFilterInternal(@NonNull HttpServletRequest request,@NonNull HttpServletResponse response,@NonNull FilterChain filterChain) throws ServletException, IOException {

        String authHeader = request.getHeader("Authorization");
        String rawToken = null;
        String username = null;
        try {
            if (authHeader != null && authHeader.startsWith("Bearer ")) {
                rawToken = authHeader.substring(7);
                username = jwtutil.extractUsername(rawToken);
                log.info("Authorization header found.");
            }

            if (username != null && SecurityContextHolder.getContext().getAuthentication() == null) {

                UserDetails userDetails = userDetailsService.loadUserByUsername(username);

                if (jwtutil.validateToken(username, userDetails, rawToken) && !expiredAccessTokenService.isExpired(rawToken)) {
                    UsernamePasswordAuthenticationToken authToken = new UsernamePasswordAuthenticationToken(userDetails, null, userDetails.getAuthorities());
                    //Direct instantiation is discouraged as it skips Spring's abstraction
                    authToken.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
                    SecurityContextHolder.getContext().setAuthentication(authToken);
                    log.info("Authentication Successful!");
                } else {
                    SecurityContextHolder.clearContext();
                    log.info("Authentication Failed!");
                }
            }

            filterChain.doFilter(request, response);
        } catch (ExpiredJwtException e) {
            SecurityContextHolder.clearContext();
            log.info("Authentication Expired!");
            errorResponse(response, e.getMessage());
        } catch (JwtException e) {
            SecurityContextHolder.clearContext();
            log.info("Invalid JWT Token!");
            errorResponse(response, e.getMessage());
        }
    }
}
