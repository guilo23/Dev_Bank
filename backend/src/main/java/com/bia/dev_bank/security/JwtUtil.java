package com.bia.dev_bank.security;

import com.bia.dev_bank.entity.CustomUserDetails;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.SignatureAlgorithm;
import io.jsonwebtoken.security.Keys;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Date;
import java.util.Map;
import javax.crypto.SecretKey;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Component;

@Component
public class JwtUtil {
  private static final Logger LOG = LoggerFactory.getLogger(JwtUtil.class);

  private final SecretKey key;
  private final Duration expiration;

  public JwtUtil(
      @Value("${jwt.secret:}") String secret, @Value("${jwt.expiration:1h}") Duration expiration) {
    this.key = buildKey(secret);
    this.expiration = expiration;
  }

  /** Without a configured secret, a random one is used: safe, but tokens die with the process. */
  private static SecretKey buildKey(String secret) {
    if (secret.isBlank()) {
      LOG.warn("JWT_SECRET is not set: using a random key, tokens will not survive a restart");
      return Keys.secretKeyFor(SignatureAlgorithm.HS256);
    }
    return Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
  }

  public String generateToken(UserDetails userDetails) {
    CustomUserDetails user = (CustomUserDetails) userDetails;
    Date now = new Date();
    return Jwts.builder()
        .setClaims(Map.of("customerId", user.getId()))
        .setSubject(user.getUsername())
        .setIssuedAt(now)
        .setExpiration(new Date(now.getTime() + expiration.toMillis()))
        .signWith(key, SignatureAlgorithm.HS256)
        .compact();
  }

  /** Verifies signature and expiration, throwing a JwtException when the token is not valid. */
  public String extractUsername(String token) {
    Claims claims = Jwts.parserBuilder().setSigningKey(key).build().parseClaimsJws(token).getBody();
    return claims.getSubject();
  }
}
