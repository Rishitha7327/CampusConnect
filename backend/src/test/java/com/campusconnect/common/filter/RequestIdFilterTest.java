package com.campusconnect.common.filter;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.UUID;

import com.campusconnect.common.constants.AppConstants;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.mock.web.MockFilterChain;

class RequestIdFilterTest {

    private final RequestIdFilter filter = new RequestIdFilter();

    @Test
    void generatesAndReturnsRequestIdWhenHeaderIsAbsent() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest();
        MockHttpServletResponse response = new MockHttpServletResponse();

        filter.doFilter(request, response, new MockFilterChain());

        String requestId = response.getHeader(AppConstants.REQUEST_ID_HEADER);
        assertThat(UUID.fromString(requestId)).isNotNull();
        assertThat(request.getAttribute(RequestIdFilter.REQUEST_ID_ATTRIBUTE)).isEqualTo(requestId);
    }

    @Test
    void replacesInvalidCallerSuppliedRequestId() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader(AppConstants.REQUEST_ID_HEADER, "invalid\r\nvalue");
        MockHttpServletResponse response = new MockHttpServletResponse();

        filter.doFilter(request, response, new MockFilterChain());

        assertThat(response.getHeader(AppConstants.REQUEST_ID_HEADER)).isNotEqualTo("invalid\r\nvalue");
        assertThat(UUID.fromString(response.getHeader(AppConstants.REQUEST_ID_HEADER))).isNotNull();
    }

    @Test
    void preservesValidCallerSuppliedRequestId() throws Exception {
        String expectedId = UUID.randomUUID().toString();
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader(AppConstants.REQUEST_ID_HEADER, expectedId);
        MockHttpServletResponse response = new MockHttpServletResponse();

        filter.doFilter(request, response, new MockFilterChain());

        assertThat(response.getHeader(AppConstants.REQUEST_ID_HEADER)).isEqualTo(expectedId);
    }
}
