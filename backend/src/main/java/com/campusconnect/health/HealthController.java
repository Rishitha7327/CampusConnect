package com.campusconnect.health;

import com.campusconnect.common.constants.AppConstants;
import com.campusconnect.common.dto.ApiResponse;
import com.campusconnect.common.dto.HealthResponse;
import com.campusconnect.common.filter.RequestIdFilter;

import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Confirms that the application process is running. It deliberately does not touch the
 * database or return configuration; database health is reported by /actuator/health.
 */
@RestController
@RequestMapping("/api/health")
public class HealthController {

    @GetMapping
    public ApiResponse<HealthResponse> health(
            @RequestAttribute(RequestIdFilter.REQUEST_ID_ATTRIBUTE) String requestId) {
        return ApiResponse.of(
                new HealthResponse(AppConstants.STATUS_UP, AppConstants.APPLICATION_NAME), requestId);
    }
}
