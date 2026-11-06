package com.loja.virtual.service;

import com.loja.virtual.model.Usuario;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import jakarta.annotation.PostConstruct;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Function;
import javax.crypto.SecretKey;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Service
public class JwtService {

  @Value("${jwt.secret}")
  private String secret;

  @Value("${jwt.expiration}")
  private long expiration;

  @PostConstruct
  void validateConfiguration() {
    getSigningKey();
    if (expiration <= 0) throw new IllegalStateException("JWT_EXPIRATION inválido.");
  }

  public String generateToken(Usuario usuario) {
    Map<String, Object> claims = new HashMap<>();
    claims.put("role", usuario.getRole().name());
    claims.put("sv", usuario.getVersaoSessao());
    return buildToken(claims, usuario.getUsername());
  }

  private String buildToken(Map<String, Object> claims, String subject) {
    return Jwts.builder()
        .claims(claims)
        .subject(subject)
        .issuedAt(new Date())
        .expiration(new Date(System.currentTimeMillis() + expiration))
        .signWith(getSigningKey())
        .compact();
  }

  public String extractUsername(String token) {
    return extractClaim(token, Claims::getSubject);
  }

  public boolean isTokenValid(String token, Usuario usuario) {
    var claims = extractAllClaims(token);
    Object version = claims.get("sv");
    long sessao = version == null ? 0 : version instanceof Number n ? n.longValue() : -1;
    return usuario.getUsername().equals(claims.getSubject())
        && claims.getExpiration().after(new Date())
        && sessao == usuario.getVersaoSessao();
  }

  public boolean isTokenExpired(String token) {
    return extractExpiration(token).before(new Date());
  }

  public long getExpiration() {
    return expiration;
  }

  private Date extractExpiration(String token) {
    return extractClaim(token, Claims::getExpiration);
  }

  private <T> T extractClaim(String token, Function<Claims, T> claimsResolver) {
    final Claims claims = extractAllClaims(token);
    return claimsResolver.apply(claims);
  }

  private Claims extractAllClaims(String token) {
    return Jwts.parser().verifyWith(getSigningKey()).build().parseSignedClaims(token).getPayload();
  }

  private SecretKey getSigningKey() {
    if (!secret.matches("[a-fA-F0-9]{64,}") || secret.length() % 2 != 0)
      throw new IllegalStateException(
          "JWT_SECRET deve conter pelo menos 64 caracteres hexadecimais.");
    byte[] keyBytes = java.util.HexFormat.of().parseHex(secret);
    return Keys.hmacShaKeyFor(keyBytes);
  }
}
