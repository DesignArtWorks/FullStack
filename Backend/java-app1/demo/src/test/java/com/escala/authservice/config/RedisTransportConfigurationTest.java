package com.escala.authservice.config;

import io.lettuce.core.ClientOptions;
import org.junit.jupiter.api.Test;
import org.springframework.boot.data.redis.autoconfigure.DataRedisProperties;
import org.springframework.mock.env.MockEnvironment;

import static org.junit.jupiter.api.Assertions.*;

class RedisTransportConfigurationTest {
    private final RedisTransportConfiguration config = new RedisTransportConfiguration();
    private final DataRedisProperties redis = new DataRedisProperties();
    private final MockEnvironment env = new MockEnvironment();

    @Test
    void plaintextRequiresOneExplicitLocalProfileAndNoNamedUser() {
        reject();
        env.setActiveProfiles("development", "production");
        reject();
        env.setActiveProfiles("homolog");
        reject();
        env.setActiveProfiles("development");
        assertNotNull(config.redisTransport(redis, env));
        redis.setUsername("spring");
        reject();
    }

    @Test
    void managedEndpointRequiresCertificateVerificationAndNamedCredentials() {
        env.setActiveProfiles("production");
        redis.getSsl().setEnabled(true);
        reject();
        redis.setUsername("spring");
        reject();
        redis.setPassword(java.util.UUID.randomUUID().toString());
        redis.setUsername("default");
        reject();
        redis.setUsername("spring");
        redis.getSsl().setVerifyHostname(false);
        reject();
        redis.getSsl().setVerifyHostname(true);
        redis.setUrl("redis://localhost");
        reject();
        redis.setUrl(null);
        var builder = ClientOptions.builder();
        config.redisTransport(redis, env).customize(builder);
        var options = builder.build();
        assertTrue(options.isAutoReconnect());
        assertEquals(ClientOptions.DisconnectedBehavior.REJECT_COMMANDS, options.getDisconnectedBehavior());
        assertTrue(options.getReplayFilter().test(null));
    }

    private void reject() {
        assertThrows(IllegalStateException.class, () -> config.redisTransport(redis, env));
    }
}
