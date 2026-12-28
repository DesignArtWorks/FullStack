package com.escala.authservice.service;

import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.dao.QueryTimeoutException;
import org.springframework.mock.env.MockEnvironment;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.mock.web.MockHttpServletRequest;

import java.time.Duration;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PublicEndpointProtectionServiceTest {

    @Mock
    private StringRedisTemplate redisTemplate;

    @Mock
    private RecaptchaService recaptchaService;

    private PublicEndpointProtectionService service;
    private final SimpleMeterRegistry registry = new SimpleMeterRegistry();

    @BeforeEach
    void setUp() {
        service = new PublicEndpointProtectionService(redisTemplate, new RedisFailurePolicy(new MockEnvironment(), registry), recaptchaService);
        ReflectionTestUtils.setField(service, "requireBff", true);
        ReflectionTestUtils.setField(service, "bffSharedSecret", "shared-secret");
        ReflectionTestUtils.setField(service, "contactLimit", 2);
        ReflectionTestUtils.setField(service, "contactWindow", Duration.ofMinutes(15));
        ReflectionTestUtils.setField(service, "leadLimit", 2);
        ReflectionTestUtils.setField(service, "leadWindow", Duration.ofMinutes(15));
    }

    @Test
    void rejectsRequestsWithoutTrustedBffHeaders() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setRemoteAddr("127.0.0.1");

        ResponseStatusException exception = assertThrows(ResponseStatusException.class,
                () -> service.protectContact(request, "lead@example.com", "planos", "token"));

        assertEquals(403, exception.getStatusCode().value());
        verify(recaptchaService, never()).verifyIfProduction(anyString());
    }

    @Test
    void acceptsRequestsWithTrustedBffHeaders() {
        @SuppressWarnings("unchecked")
        ValueOperations<String, String> valueOperations = mock(ValueOperations.class);
        when(redisTemplate.opsForValue()).thenReturn(valueOperations);
        when(valueOperations.increment(anyString())).thenReturn(1L);
        when(redisTemplate.expire(anyString(), any(Duration.class))).thenReturn(true);
        doNothing().when(recaptchaService).verifyIfProduction("token");

        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setRemoteAddr("127.0.0.1");
        request.addHeader("X-Requested-With", "escala-next-bff");
        request.addHeader("X-Escala-Bff-Secret", "shared-secret");
        request.addHeader("User-Agent", "JUnit");

        assertDoesNotThrow(() -> service.protectLead(request, "lead@example.com", "Escala", "campanha", "token"));
        verify(recaptchaService).verifyIfProduction("token");
    }

    @Test
    void rateLimitsRequestsWhenBucketIsExceeded() {
        ReflectionTestUtils.setField(service, "contactLimit", 1);
        ReflectionTestUtils.setField(service, "requireBff", false);
        @SuppressWarnings("unchecked")
        ValueOperations<String, String> values = mock(ValueOperations.class);
        when(redisTemplate.opsForValue()).thenReturn(values);
        when(values.increment(anyString())).thenReturn(1L, 2L);
        when(redisTemplate.expire(anyString(), any(Duration.class))).thenReturn(true);

        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setRemoteAddr("127.0.0.1");
        request.addHeader("User-Agent", "JUnit");

        assertDoesNotThrow(() -> service.protectContact(request, "lead@example.com", "planos", "token"));

        ResponseStatusException exception = assertThrows(ResponseStatusException.class,
                () -> service.protectContact(request, "lead@example.com", "planos", "token"));

        assertEquals(429, exception.getStatusCode().value());
        assertTrue(registry.getMeters().isEmpty());
    }

    @Test
    void rejectsBeforeRecaptchaWhenRedisTimesOut() {
        ReflectionTestUtils.setField(service, "requireBff", false);
        when(redisTemplate.opsForValue()).thenThrow(new QueryTimeoutException("private"));

        var error = assertThrows(ResponseStatusException.class, () -> service.protectContact(
                new MockHttpServletRequest(), "test@example.invalid", "test", "token"));

        assertEquals(503, error.getStatusCode().value());
        assertEquals(1, registry.get("escala.redis.failures").tags("operation", "rate_limit", "outcome", "blocked").counter().count());
        verify(recaptchaService, never()).verifyIfProduction(anyString());
    }

    @Test
    void rejectsAnUnconfirmedExpiryAndRecoversWithoutRestart() {
        ReflectionTestUtils.setField(service, "requireBff", false);
        @SuppressWarnings("unchecked")
        ValueOperations<String, String> values = mock(ValueOperations.class);
        when(redisTemplate.opsForValue()).thenReturn(values);
        when(values.increment(anyString())).thenReturn(1L, 2L);
        when(redisTemplate.expire(anyString(), any(Duration.class))).thenReturn(false, true);
        var request = new MockHttpServletRequest();

        var error = assertThrows(ResponseStatusException.class,
                () -> service.protectContact(request, "test@example.invalid", "test", "token"));

        assertEquals(503, error.getStatusCode().value());
        assertEquals(1, registry.get("escala.redis.failures").tags("operation", "rate_limit", "outcome", "blocked").counter().count());
        verify(recaptchaService, never()).verifyIfProduction(anyString());
        assertDoesNotThrow(() -> service.protectContact(request, "test@example.invalid", "test", "token"));
        verify(recaptchaService).verifyIfProduction("token");
    }
}
