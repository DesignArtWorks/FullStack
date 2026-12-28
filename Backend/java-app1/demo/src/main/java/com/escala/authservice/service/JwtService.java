package com.escala.authservice.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.BadJwtException;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.JwtTimestampValidator;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.stereotype.Service;

import javax.crypto.spec.SecretKeySpec;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.Map;
import java.util.UUID;
import java.util.regex.Pattern;

@Service
public class JwtService {
    private static final Pattern COMPACT_JWS = Pattern.compile("[A-Za-z0-9_-]+\\.[A-Za-z0-9_-]+\\.[A-Za-z0-9_-]+");
    private final JwtEncoder encoder;
    private final JwtDecoder decoder;
    private final long jwtExpiration;

    public JwtService(@Value("${application.security.jwt.secret-key}") String secret,
                      @Value("${application.security.jwt.expiration}") long jwtExpiration) {
        byte[] bytes = Base64.getDecoder().decode(secret);
        if (bytes.length < 32 || jwtExpiration <= 0) {
            throw new IllegalArgumentException("Invalid JWT signing configuration");
        }
        var key = new SecretKeySpec(bytes, "HmacSHA256");
        encoder = NimbusJwtEncoder.withSecretKey(key).algorithm(MacAlgorithm.HS256).build();
        var verifier = NimbusJwtDecoder.withSecretKey(key).macAlgorithm(MacAlgorithm.HS256).build();
        verifier.setJwtValidator(new JwtTimestampValidator(Duration.ZERO));
        decoder = verifier;
        this.jwtExpiration = jwtExpiration;
    }

    public String generateToken(Map<String, Object> extraClaims, UserDetails userDetails) {
        Instant now = Instant.now();
        var claims = JwtClaimsSet.builder();
        extraClaims.forEach((name, value) -> claims.claim(name, value instanceof UUID ? value.toString() : value));
        var payload = claims.subject(userDetails.getUsername())
                .issuedAt(now)
                .expiresAt(now.plusMillis(jwtExpiration))
                .build();
        var header = JwsHeader.with(MacAlgorithm.HS256).build();
        return encoder.encode(JwtEncoderParameters.from(header, payload)).getTokenValue();
    }

    public UUID verifiedUserId(String token) {
        // Only signed compact tokens are part of the BFF contract. Never process JWE.
        if (!COMPACT_JWS.matcher(token).matches()) {
            throw new BadJwtException("Invalid access token format");
        }
        var jwt = decoder.decode(token);
        if (jwt.getHeaders().containsKey("zip") || jwt.getExpiresAt() == null
                || !jwt.getExpiresAt().isAfter(Instant.now())) {
            throw new BadJwtException("Invalid access token");
        }
        if (!(jwt.getClaims().get("id") instanceof String id) || !id.equals(jwt.getSubject())) {
            throw new BadJwtException("Invalid access token identity");
        }
        UUID userId = UUID.fromString(id);
        if (!userId.toString().equals(id)) {
            throw new BadJwtException("Invalid user identifier");
        }
        return userId;
    }
}
