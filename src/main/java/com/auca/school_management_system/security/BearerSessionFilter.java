package com.auca.school_management_system.security;

import java.io.IOException;
import java.time.Instant;
import java.util.List;

import org.springframework.http.HttpHeaders;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

import com.auca.school_management_system.repository.AuthSessionRepository;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

public class BearerSessionFilter extends OncePerRequestFilter {
    private final AuthSessionRepository sessions;
    private final SessionTokenService tokens;

    public BearerSessionFilter(AuthSessionRepository sessions, SessionTokenService tokens) {
        this.sessions = sessions;
        this.tokens = tokens;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String header = request.getHeader(HttpHeaders.AUTHORIZATION);
        if (header != null && header.startsWith("Bearer ")) {
            String token = header.substring(7).trim();
            if (!token.isEmpty()) {
                sessions.findByTokenHashAndExpiresAtAfter(tokens.hash(token), Instant.now())
                        .filter(session -> session.getUser().isEnabled())
                        .ifPresent(session -> {
                            UserPrincipal principal = UserPrincipal.from(session.getUser());
                            var authentication = new UsernamePasswordAuthenticationToken(principal, null,
                                    List.of(new SimpleGrantedAuthority("ROLE_" + principal.role().name())));
                            SecurityContextHolder.getContext().setAuthentication(authentication);
                        });
            }
        }
        chain.doFilter(request, response);
    }
}
