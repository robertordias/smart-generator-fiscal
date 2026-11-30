package br.com.fiscal.unit.security;

import static br.com.fiscal.unit.support.Fixtures.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import br.com.fiscal.infrastructure.AuditContext;
import br.com.fiscal.model.AuditModels.RequestEvent;
import br.com.fiscal.security.RequestAuditFilter;
import br.com.fiscal.service.SecurityAuditService;

import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;

import jakarta.servlet.ServletException;

import org.junit.jupiter.api.*;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.*;
import org.mockito.junit.jupiter.MockitoExtension;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.mock.web.*;
import org.springframework.web.servlet.HandlerMapping;

import java.util.Map;
import java.util.UUID;

@Tag("unit")
@ExtendWith(MockitoExtension.class)
class RequestAuditFilterTest {
    @Mock SecurityAuditService audit;
    @InjectMocks RequestAuditFilter filter;
    ListAppender<ILoggingEvent> logs;
    Logger logger;

    @BeforeEach
    void captureLogs() {
        logger = (Logger) LoggerFactory.getLogger("fiscal.audit");
        logs = new ListAppender<>();
        logs.start();
        logger.addAppender(logs);
    }

    @AfterEach
    void cleanup() {
        logger.detachAppender(logs);
        logs.stop();
        MDC.clear();
    }

    @Test
    void recordsMetadataButNeverBodyHeadersEmailTaxIdOrQueryString() throws Exception {
        var request = new MockHttpServletRequest("POST", "/api/issuers/11222333000181");
        request.setContent(
                "{\"password\":\"SECRET-PASSWORD\",\"pfxBase64\":\"SECRET-CERTIFICATE\"}"
                        .getBytes());
        request.setQueryString("token=SECRET-TOKEN");
        request.addHeader("Authorization", "Bearer SECRET-ACCESS");
        request.addHeader("X-Request-ID", "forged\r\nSECRET-LOG-INJECTION");
        request.setAttribute(AuditContext.ACTOR_ATTRIBUTE, manager());
        request.setAttribute(HandlerMapping.BEST_MATCHING_PATTERN_ATTRIBUTE, "/api/issuers/{id}");
        request.setAttribute(
                HandlerMapping.URI_TEMPLATE_VARIABLES_ATTRIBUTE, Map.of("id", ISSUER.toString()));
        var response = new MockHttpServletResponse();
        MDC.put(AuditContext.REQUEST_ID, "outer-context");
        filter.doFilter(request, response, (a, b) -> response.setStatus(201));
        var event = ArgumentCaptor.forClass(RequestEvent.class);
        verify(audit).record(event.capture());
        assertEquals(
                UUID.fromString(response.getHeader("X-Request-ID")), event.getValue().requestId());
        assertEquals("/api/issuers/{id}", event.getValue().route());
        assertEquals(ISSUER, event.getValue().resourceId());
        assertEquals(201, event.getValue().status());
        assertEquals("outer-context", MDC.get(AuditContext.REQUEST_ID));
        String output =
                logs.list.stream()
                        .map(ILoggingEvent::getFormattedMessage)
                        .reduce("", String::concat);
        for (String secret :
                new String[] {
                    "SECRET-", "11222333000181", "manager@example.test", "protected-hash"
                }) assertFalse(output.contains(secret), output);
        assertTrue(output.contains("event=HTTP_REQUEST"));
    }

    @Test
    void auditFailureDoesNotChangeResponseAndDoesNotExposeDatabaseError() throws Exception {
        doThrow(new IllegalStateException("SECRET-SQL-PARAMETERS")).when(audit).record(any());
        var request = new MockHttpServletRequest("POST", "/api/auth/logout");
        var response = new MockHttpServletResponse();
        filter.doFilter(request, response, (a, b) -> response.setStatus(204));
        assertEquals(204, response.getStatus());
        assertNull(MDC.get(AuditContext.REQUEST_ID));
        String output =
                logs.list.stream()
                        .map(ILoggingEvent::getFormattedMessage)
                        .reduce("", String::concat);
        assertTrue(output.contains("AUDIT_WRITE_FAILED"));
        assertFalse(output.contains("SECRET-SQL"));
    }

    @Test
    void escapingFailureIsRecordedAsFailedInsteadOfSuccessAndContextIsCleared() {
        var request = new MockHttpServletRequest("POST", "/api/nfse/prepare");
        var response = new MockHttpServletResponse();
        assertThrows(
                ServletException.class,
                () ->
                        filter.doFilter(
                                request,
                                response,
                                (a, b) -> {
                                    throw new ServletException("SECRET-BODY");
                                }));
        var event = ArgumentCaptor.forClass(RequestEvent.class);
        verify(audit).record(event.capture());
        assertEquals(500, event.getValue().status());
        assertNull(MDC.get(AuditContext.REQUEST_ID));
        assertFalse(logs.list.toString().contains("SECRET-BODY"));
    }

    @Test
    void highFrequencySessionChecksDoNotFloodTheAuditTable() throws Exception {
        filter.doFilter(
                new MockHttpServletRequest("GET", "/api/auth/session"),
                new MockHttpServletResponse(),
                (a, b) -> {});
        verifyNoInteractions(audit);
        assertTrue(logs.list.isEmpty());
    }

    @Test
    void capturesTheCreatedResourceIdFromTheBusinessOperationAndCleansIt() throws Exception {
        var request = new MockHttpServletRequest("POST", "/api/nfse/prepare");
        request.setAttribute(HandlerMapping.BEST_MATCHING_PATTERN_ATTRIBUTE, "/api/nfse/prepare");
        filter.doFilter(
                request, new MockHttpServletResponse(), (a, b) -> AuditContext.resourceId(ISSUER));
        var event = ArgumentCaptor.forClass(RequestEvent.class);
        verify(audit).record(event.capture());
        assertEquals(ISSUER, event.getValue().resourceId());
        assertNull(AuditContext.resourceId());
    }
}
