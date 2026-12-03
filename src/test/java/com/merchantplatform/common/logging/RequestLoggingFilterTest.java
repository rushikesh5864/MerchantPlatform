package com.merchantplatform.common.logging;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

class RequestLoggingFilterTest {

    private final RequestLoggingFilter filter = new RequestLoggingFilter();

    @Test
    void echoesSafeCallerRequestId() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/v1/me");
        request.addHeader(RequestLoggingFilter.REQUEST_ID_HEADER, "abc-12345");
        MockHttpServletResponse response = new MockHttpServletResponse();

        filter.doFilter(request, response, new MockFilterChain());

        assertThat(response.getHeader(RequestLoggingFilter.REQUEST_ID_HEADER)).isEqualTo("abc-12345");
    }

    @Test
    void replacesUnsafeRequestId() {
        assertThat(RequestLoggingFilter.resolveRequestId("bad id\n<script>"))
                .matches("[0-9a-f-]{36}");
        assertThat(RequestLoggingFilter.resolveRequestId(null)).matches("[0-9a-f-]{36}");
    }
}
