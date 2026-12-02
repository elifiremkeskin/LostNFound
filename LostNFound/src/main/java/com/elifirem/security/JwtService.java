package com.elifirem.security;

import com.elifirem.entity.User;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;

@Service
public class JwtService {

    // En az 32 karakterlik gizli anahtar (application.properties'den okunur veya varsayılan kullanılır)
    @Value("${jwt.secret:LostNFoundSuperSecretKeyForJwtAuthentication2026!}")
    private String secretKey;

    @Value("${jwt.expiration:86400000}") // 24 saat (ms)
    private long jwtExpiration;

    private SecretKey getSigningKey() {
        return Keys.hmacShaKeyFor(secretKey.getBytes(StandardCharsets.UTF_8));
    }

    public String generateToken(User user) {
        return Jwts.builder()
                .subject(user.getUsername())
                .claim("uid", user.getId())
                .claim("role", user.getRole().name())
                .issuedAt(new Date())
                .expiration(new Date(System.currentTimeMillis() + jwtExpiration))
                .signWith(getSigningKey())
                .compact();
    }

    public String extractUsername(String token) {
        return extractAllClaims(token).getSubject();
    }

    public boolean isTokenValid(String token, String username) {
        final String extractedUsername = extractUsername(token);
        return extractedUsername.equals(username) && !isTokenExpired(token);
    }

    // Token belirli bir kullanıcı kimliği içeriyorsa, yüklenen hesapla aynı olmalıdır.
    // Böylece silinmiş bir kullanıcının (aynı kullanıcı adıyla yeniden açılmış) yeni hesabı kullanması engellenir.
    // "uid" claim'i olmayan eski tokenlar süreleri dolana kadar (en fazla 24 saat) kabul edilir.
    public boolean matchesUserId(String token, Long userId) {
        Object uid = extractAllClaims(token).get("uid");
        return !(uid instanceof Number) || ((Number) uid).longValue() == userId;
    }

    private boolean isTokenExpired(String token) {
        return extractAllClaims(token).getExpiration().before(new Date());
    }

    private Claims extractAllClaims(String token) {
        return Jwts.parser()
                .verifyWith(getSigningKey())
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }
}
