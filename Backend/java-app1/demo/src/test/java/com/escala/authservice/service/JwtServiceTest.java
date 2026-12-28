package com.escala.authservice.service;

import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.crypto.MACSigner;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.oauth2.jwt.JwtException;

import java.security.SecureRandom;
import java.time.Instant;
import java.util.Base64;
import java.util.Date;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class JwtServiceTest {
    private final byte[] key = new SecureRandom().generateSeed(64);
    private final JwtService service = new JwtService(Base64.getEncoder().encodeToString(key), 900000);
    private final UUID id = UUID.randomUUID();

    @Test
    void issuesCompatibleHs256Claims() throws Exception {
        var user = User.withUsername(id.toString()).password("unused").authorities("USER").build();
        UUID company = UUID.randomUUID();
        String token = service.generateToken(Map.of("id", id, "roles", Set.of("USER"), "companyId", company), user);
        assertEquals(id, service.verifiedUserId(token));
        var signed = SignedJWT.parse(token);
        var claims = signed.getJWTClaimsSet();
        assertEquals(JWSAlgorithm.HS256, signed.getHeader().getAlgorithm());
        assertEquals(company.toString(), claims.getStringClaim("companyId"));
        assertEquals(Set.of("USER"), Set.copyOf(claims.getStringListClaim("roles")));
        assertEquals(900000, claims.getExpirationTime().getTime() - claims.getIssueTime().getTime());
    }

    @Test
    void acceptsLegacyShapeWithoutTypeHeader() throws Exception {
        assertEquals(id, service.verifiedUserId(sign(header(), claims())));
    }

    @Test
    void rejectsWrongKeyAlgorithmCompressionAndInvalidFormats() throws Exception {
        var other = new JwtService(Base64.getEncoder().encodeToString(new SecureRandom().generateSeed(64)), 900000);
        String signed = sign(header(), claims());
        assertThrows(JwtException.class, () -> other.verifiedUserId(signed));
        assertRejected(sign(new JWSHeader.Builder(JWSAlgorithm.HS512), claims()));
        assertRejected(sign(header().customParam("zip", "DEF"), claims()));
        assertRejected("a.b.c.d.e");
        assertRejected("a.b.");
        assertRejected("invalid");
    }

    @Test
    void requiresValidTimeAndMatchingIdentity() throws Exception {
        assertRejected(sign(header(), claims().expirationTime(null)));
        assertRejected(sign(header(), claims().expirationTime(Date.from(Instant.now().minusSeconds(1)))));
        assertRejected(sign(header(), claims().notBeforeTime(Date.from(Instant.now().plusSeconds(10)))));
        assertRejected(sign(header(), claims().subject(UUID.randomUUID().toString())));
        assertRejected(sign(header(), claims().claim("id", null)));
    }

    @Test
    void refusesShortKeysAndNonPositiveLifetime() {
        assertThrows(IllegalArgumentException.class, () -> new JwtService("", 900000));
        assertThrows(IllegalArgumentException.class, () -> new JwtService(Base64.getEncoder().encodeToString(key), 0));
    }

    private void assertRejected(String token) {
        assertThrows(JwtException.class, () -> service.verifiedUserId(token));
    }

    private JWSHeader.Builder header() {
        return new JWSHeader.Builder(JWSAlgorithm.HS256);
    }

    private JWTClaimsSet.Builder claims() {
        return new JWTClaimsSet.Builder().subject(id.toString()).claim("id", id.toString())
                .expirationTime(Date.from(Instant.now().plusSeconds(900)));
    }

    private String sign(JWSHeader.Builder header, JWTClaimsSet.Builder claims) throws Exception {
        var signed = new SignedJWT(header.build(), claims.build());
        signed.sign(new MACSigner(key));
        return signed.serialize();
    }
}
