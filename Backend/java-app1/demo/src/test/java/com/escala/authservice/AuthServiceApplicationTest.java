package com.escala.authservice;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.Properties;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class AuthServiceApplicationTest {
    @Test
    void localFileOnlyFillsMissingSettings(@TempDir Path dir) throws IOException {
        Path file = Files.writeString(dir.resolve(".env"), """
                REDIS_HOST=redis
                REDIS_PORT=6379
                REDIS_PASSWORD=
                OPTIONAL=obsolete
                FALLBACK=old
                FALLBACK='a=b'
                """);
        var properties = new Properties();
        properties.setProperty("REDIS_PORT", "6500");
        var environment = Map.of("REDIS_HOST", "127.0.0.1", "REDIS_PASSWORD", "fixture", "OPTIONAL", "");

        AuthServiceApplication.loadEnv(file.toFile(), environment, properties);

        assertFalse(properties.containsKey("REDIS_HOST"));
        assertFalse(properties.containsKey("REDIS_PASSWORD"));
        assertFalse(properties.containsKey("OPTIONAL"));
        assertEquals("6500", properties.getProperty("REDIS_PORT"));
        assertEquals("a=b", properties.getProperty("FALLBACK"));
    }
}
