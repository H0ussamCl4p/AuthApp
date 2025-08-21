package com.example.AuthApp.security;

import com.example.AuthApp.repository.UserRepository;
import com.example.AuthApp.service.CustomUserDetails;
import com.example.AuthApp.service.JwtService;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.Set;

@Component
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private static final Set<String> PUBLIC_PATHS = Set.of(
            "/api/auth/login","/api/auth/register","/api/auth/verify","/api/auth/verify-otp",
            "/api/auth/resend-otp","/api/auth/forgot-password","/api/auth/reset-password",
            "/api/auth/refresh","/api/auth/refresh-token"
    );

    private static final String[] COOKIE_CANDIDATES = {
            "access_token","ACCESS_TOKEN","jwt","token"
    };

    private final JwtService jwtService;
    private final UserRepository userRepository;

    public JwtAuthenticationFilter(JwtService jwtService, UserRepository userRepository) {
        this.jwtService = jwtService;
        this.userRepository = userRepository;
    }

    /** Skip preflight and public endpoints */
    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        if ("OPTIONS".equalsIgnoreCase(request.getMethod())) return true;
        String path = request.getRequestURI();
        if (path != null && path.endsWith("/")) path = path.substring(0, path.length() - 1);
        return PUBLIC_PATHS.contains(path);
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain chain)
            throws ServletException, IOException {

        // Already authenticated?
        if (SecurityContextHolder.getContext().getAuthentication() != null) {
            chain.doFilter(request, response);
            return;
        }

        // 1) Try Authorization: Bearer
        String token = extractBearer(request);

        // 2) Fallback to cookies
        if (token == null) token = extractFromCookies(request);

        if (token == null) {
            chain.doFilter(request, response);
            return;
        }

        final String email;
        try {
            email = jwtService.extractEmail(token);
        } catch (Exception e) {
            chain.doFilter(request, response);
            return;
        }

        var optUser = userRepository.findByEmailIgnoreCase(email);
        if (optUser.isEmpty()) {
            chain.doFilter(request, response);
            return;
        }

        var user = optUser.get();
        try {
            if (jwtService.isTokenValid(token, user)) {
                CustomUserDetails cud = new CustomUserDetails(user);
                var auth = new UsernamePasswordAuthenticationToken(cud, null, cud.getAuthorities());
                auth.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
                SecurityContextHolder.getContext().setAuthentication(auth);
            }
        } catch (Exception ignored) {}

        chain.doFilter(request, response);
    }

    private String extractBearer(HttpServletRequest request) {
        final String h = request.getHeader("Authorization");
        if (h == null) return null;
        final String lower = h.toLowerCase();
        if (!lower.startsWith("bearer ")) return null;
        String t = h.substring(lower.indexOf(' ') + 1).trim();
        return (t.isEmpty() || t.chars().filter(c -> c == '.').count() != 2) ? null : t;
    }

    private String extractFromCookies(HttpServletRequest request) {
        Cookie[] cookies = request.getCookies();
        if (cookies == null) return null;
        for (Cookie c : cookies) {
            for (String name : COOKIE_CANDIDATES) {
                if (name.equals(c.getName())) {
                    String v = c.getValue();
                    if (v == null) return null;
                    String vv = v.startsWith("Bearer ") ? v.substring(7).trim() : v.trim();
                    return (vv.isEmpty() || vv.chars().filter(ch -> ch == '.').count() != 2) ? null : vv;
                }
            }
        }
        return null;
    }
}
