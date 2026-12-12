package com.copmap.foms.iam.internal;

import com.copmap.foms.iam.AuthenticatedUser;
import com.copmap.foms.iam.Role;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.util.Date;
import java.util.UUID;

@Component
class JwtService {

    private final SecretKey signingKey;
    private final long expirationMs;

    JwtService(
            @Value("${foms.security.jwt-secret}") String secretBase64,
            @Value("${foms.security.jwt-expiration-ms}") long expirationMs
    ) {
        this.signingKey = Keys.hmacShaKeyFor(Decoders.BASE64.decode(secretBase64));
        this.expirationMs = expirationMs;
    }

    String generateToken(UserEntity user) {
        Date now = new Date();
        Date expiry = new Date(now.getTime() + expirationMs);
        return Jwts.builder()
                .subject(user.getId().toString())
                .claim("email", user.getEmail())
                .claim("role", user.getRole().name())
                .claim("departmentId", user.getDepartmentId() != null ? user.getDepartmentId().toString() : null)
                .claim("zoneId", user.getPrimaryZoneId() != null ? user.getPrimaryZoneId().toString() : null)
                .issuedAt(now)
                .expiration(expiry)
                .signWith(signingKey)
                .compact();
    }

    AuthenticatedUser parseToken(String token) {
        Claims claims = Jwts.parser()
                .verifyWith(signingKey)
                .build()
                .parseSignedClaims(token)
                .getPayload();

        UUID userId = UUID.fromString(claims.getSubject());
        String email = claims.get("email", String.class);
        Role role = Role.valueOf(claims.get("role", String.class));
        String deptRaw = claims.get("departmentId", String.class);
        String zoneRaw = claims.get("zoneId", String.class);

        return new AuthenticatedUser(
                userId,
                email,
                role,
                deptRaw != null ? UUID.fromString(deptRaw) : null,
                zoneRaw != null ? UUID.fromString(zoneRaw) : null
        );
    }
}
