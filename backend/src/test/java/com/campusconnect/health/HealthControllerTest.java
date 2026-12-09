package com.campusconnect.health;

import static org.assertj.core.api.Assertions.assertThat;

import com.campusconnect.common.dto.ApiResponse;
import com.campusconnect.common.dto.HealthResponse;

import org.junit.jupiter.api.Test;

class HealthControllerTest {

    @Test
    void healthReturnsStandardResponseWithRequestId() {
        ApiResponse<HealthResponse> response = new HealthController().health("request-123");

        assertThat(response.requestId()).isEqualTo("request-123");
        assertThat(response.data().status()).isEqualTo("UP");
        assertThat(response.data().application()).isEqualTo("CampusConnect 2.0");
    }
}
