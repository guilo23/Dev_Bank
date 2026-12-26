package com.bia.dev_bank.security;

import io.jsonwebtoken.JwtException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

@Component
@RequiredArgsConstructor
public class JwtAuthFilter extends OncePerRequestFilter {
  private static final String PREFIX = "Bearer ";

  private final JwtUtil jwtUtil;
  private final CustomDetailService userDetailsService;

  @Override
  protected void doFilterInternal(
      HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
      throws ServletException, IOException {
    String header = request.getHeader("Authorization");
    if (header != null && header.startsWith(PREFIX)) {
      try {
        var user =
            userDetailsService.loadUserByUsername(
                jwtUtil.extractUsername(header.substring(PREFIX.length())));
        SecurityContextHolder.getContext()
            .setAuthentication(
                new UsernamePasswordAuthenticationToken(user, null, user.getAuthorities()));
      } catch (JwtException | IllegalArgumentException | UsernameNotFoundException e) {
        // Carry on as anonymous: protected routes answer 401.
        logger.debug("Rejected bearer token", e);
      }
    }
    filterChain.doFilter(request, response);
  }
}
