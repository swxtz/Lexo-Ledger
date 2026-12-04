package com.swxtz.lexoledger.infra.web;

import jakarta.servlet.FilterChain;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.slf4j.MDC;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;

class CorrelationIdFilterTest {

    private final CorrelationIdFilter filter = new CorrelationIdFilter();

    @Test
    @DisplayName("Should generate UUID correlationId and clean MDC after request")
    void shouldGenerateCorrelationIdWhenMissing() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest();
        MockHttpServletResponse response = new MockHttpServletResponse();
        AtomicReference<String> capturedMdcValue = new AtomicReference<>();

        FilterChain chain = (req, res) -> capturedMdcValue.set(MDC.get(CorrelationIdFilter.MDC_CORRELATION_ID_KEY));

        filter.doFilter(request, response, chain);

        String responseHeader = response.getHeader(CorrelationIdFilter.CORRELATION_ID_HEADER);
        assertThat(responseHeader).isNotBlank();
        assertThatCode(() -> UUID.fromString(responseHeader)).doesNotThrowAnyException();
        assertThat(capturedMdcValue.get()).isEqualTo(responseHeader);
        assertThat(MDC.get(CorrelationIdFilter.MDC_CORRELATION_ID_KEY)).isNull();
    }

    @Test
    @DisplayName("Should preserve incoming X-Request-ID header from upstream proxy")
    void shouldPreserveIncomingCorrelationId() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader(CorrelationIdFilter.CORRELATION_ID_HEADER, "traefik-req-998877");
        MockHttpServletResponse response = new MockHttpServletResponse();
        AtomicReference<String> capturedMdcValue = new AtomicReference<>();

        FilterChain chain = (req, res) -> capturedMdcValue.set(MDC.get(CorrelationIdFilter.MDC_CORRELATION_ID_KEY));

        filter.doFilter(request, response, chain);

        assertThat(capturedMdcValue.get()).isEqualTo("traefik-req-998877");
        assertThat(response.getHeader(CorrelationIdFilter.CORRELATION_ID_HEADER)).isEqualTo("traefik-req-998877");
        assertThat(MDC.get(CorrelationIdFilter.MDC_CORRELATION_ID_KEY)).isNull();
    }
}