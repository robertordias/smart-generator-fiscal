package br.com.fiscal.integration;

import br.com.fiscal.config.NfseSettings;
import br.com.fiscal.model.CertificateModels;

import com.fasterxml.jackson.databind.ObjectMapper;

import org.springframework.stereotype.Component;

import java.net.http.*;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;
import java.util.concurrent.*;
import java.util.concurrent.Flow;

import javax.net.ssl.SSLParameters;

@Component
public class HttpNationalGateway implements NationalGateway {
    private static final org.slf4j.Logger log =
            org.slf4j.LoggerFactory.getLogger(HttpNationalGateway.class);
    private final NfseSettings settings;
    private final ObjectMapper json;

    public HttpNationalGateway(NfseSettings settings, ObjectMapper json) {
        this.settings = settings;
        this.json = json;
    }

    private final java.util.Map<String, io.github.resilience4j.circuitbreaker.CircuitBreaker>
            breakers = new java.util.concurrent.ConcurrentHashMap<>();
    private final io.github.resilience4j.retry.Retry queryRetry =
            io.github.resilience4j.retry.Retry.of(
                    "fiscal-read",
                    io.github.resilience4j.retry.RetryConfig.<Reply>custom()
                            .maxAttempts(3)
                            .intervalFunction(
                                    io.github.resilience4j.core.IntervalFunction
                                            .ofExponentialRandomBackoff(200L, 2.0, 0.5, 2000L))
                            .retryExceptions(java.io.IOException.class)
                            .ignoreExceptions(javax.net.ssl.SSLException.class)
                            .retryOnResult(
                                    r ->
                                            r.status() == 502
                                                    || r.status() == 503
                                                    || r.status() == 504)
                            .build());

    @Override
    public Reply exchange(
            String environment,
            String method,
            String path,
            String payload,
            CertificateModels.Material material)
            throws Exception {
        if (!java.util.Set.of("GET", "POST").contains(method)
                || !path.matches("nfse|dps/DPS[0-9]+|nfse/[0-9]{50}(?:/eventos(?:/101101)?)?"))
            throw new IllegalArgumentException("Destino fiscal inválido");
        var breaker =
                breakers.computeIfAbsent(
                        environment,
                        key ->
                                io.github.resilience4j.circuitbreaker.CircuitBreaker.of(
                                        key,
                                        io.github.resilience4j.circuitbreaker.CircuitBreakerConfig
                                                .<Reply>custom()
                                                .slidingWindowSize(20)
                                                .minimumNumberOfCalls(5)
                                                .waitDurationInOpenState(
                                                        java.time.Duration.ofSeconds(30))
                                                .recordExceptions(java.io.IOException.class)
                                                .recordResult(r -> ((Reply) r).status() >= 500)
                                                .build()));
        java.util.concurrent.Callable<Reply> call =
                () ->
                        breaker.executeCallable(
                                () -> exchangeOnce(environment, method, path, payload, material));
        return method.equals("GET") ? queryRetry.executeCallable(call) : call.call();
    }

    protected Reply exchangeOnce(
            String environment,
            String method,
            String path,
            String payload,
            CertificateModels.Material material)
            throws Exception {
        settings.enabled(environment);
        var ssl = new SSLParameters();
        ssl.setProtocols(new String[] {"TLSv1.3", "TLSv1.2"});
        ssl.setEndpointIdentificationAlgorithm("HTTPS");
        try (var client =
                HttpClient.newBuilder()
                        .version(HttpClient.Version.HTTP_1_1)
                        .sslContext(material.sslContext())
                        .sslParameters(ssl)
                        .connectTimeout(Duration.ofSeconds(15))
                        .followRedirects(HttpClient.Redirect.NEVER)
                        .build()) {
            var request =
                    HttpRequest.newBuilder(settings.endpoint(environment, path))
                            .timeout(Duration.ofSeconds(method.equals("GET") ? 15 : 45))
                            .header("Accept", "application/json")
                            .header("User-Agent", "Smart-Generator-Fiscal/1.0")
                            .header(
                                    "X-Correlation-ID",
                                    br.com.fiscal.infrastructure.AuditContext.requestId()
                                            .toString());
            if (method.equals("POST"))
                request.header("Content-Type", "application/json")
                        .POST(HttpRequest.BodyPublishers.ofString(payload, StandardCharsets.UTF_8));
            else request.GET();
            HttpResponse<byte[]> response;
            try {
                response = client.send(request.build(), info -> new LimitedBody());
            } catch (java.io.IOException ex) {
                log.warn("event=FISCAL_TRANSPORT_FAILURE type={}", ex.getClass().getSimpleName());
                throw ex;
            }
            try {
                return new Reply(response.statusCode(), json.readTree(response.body()));
            } catch (Exception ex) {
                return new Reply(
                        response.statusCode(),
                        json.createObjectNode()
                                .put(
                                        "transportError",
                                        "Resposta da API fora do formato JSON esperado"));
            }
        }
    }

    public static class LimitedBody implements HttpResponse.BodySubscriber<byte[]> {
        private final HttpResponse.BodySubscriber<byte[]> delegate =
                HttpResponse.BodySubscribers.ofByteArray();
        private Flow.Subscription subscription;
        private int length;

        public CompletionStage<byte[]> getBody() {
            return delegate.getBody();
        }

        public void onSubscribe(Flow.Subscription subscription) {
            this.subscription = subscription;
            delegate.onSubscribe(subscription);
        }

        public void onNext(List<ByteBuffer> buffers) {
            for (var buffer : buffers) length += buffer.remaining();
            if (length > 4_000_000) {
                subscription.cancel();
                delegate.onError(new java.io.IOException("Resposta fiscal muito grande"));
                return;
            }
            delegate.onNext(buffers);
        }

        public void onError(Throwable error) {
            delegate.onError(error);
        }

        public void onComplete() {
            delegate.onComplete();
        }
    }
}
