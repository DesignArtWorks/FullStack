package com.escala.authservice.integration;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class StatsSummaryHttpIntegrationTest extends AbstractHttpIntegrationTest {
    private static final String PATH = "/api/v1/stats/summary";

    @Test
    void requiresBothIntegerParametersWithoutEchoingInput() {
        persistTenantFixture("empresa-a");
        String token = login("owner@empresa-a.test", "empresa-a");
        for (String query : new String[]{"", "?year=2026", "?month=12", "?year=&month=12",
                "?year=2026&month=", "?year=invalid-marker&month=12", "?year=2026&month=invalid-marker"}) {
            HttpResult result = get(PATH + query, token);
            assertThat(result.status()).as(query).isEqualTo(400);
            assertThat(result.json().get("code").asString()).isEqualTo("VALIDATION_ERROR");
            assertThat(result.json().get("correlationId").asString()).isNotBlank();
            assertThat(result.body()).doesNotContain("invalid-marker", "Exception");
        }
        assertThat(get(PATH + "?year=2026&month=13", token).status()).isEqualTo(400);
    }

    @Test
    void protectsSummaryAndCountsOnlyTheAuthenticatedCompany() {
        persistTenantFixture("empresa-a");
        persistTenantFixture("empresa-b");
        String token = login("owner@empresa-a.test", "empresa-a");
        String path = PATH + "?year=2026&month=12";
        assertThat(get(path, null).status()).isIn(401, 403);
        HttpResult result = get(path, token);
        assertThat(result.status()).isEqualTo(200);
        assertThat(result.json().get("activeEmployees").asInt()).isEqualTo(1);
    }
}
