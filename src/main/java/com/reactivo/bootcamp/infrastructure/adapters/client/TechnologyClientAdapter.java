package com.reactivo.bootcamp.infrastructure.adapters.client;

import com.reactivo.bootcamp.domain.spi.TechnologyClientPort;
import com.reactivo.bootcamp.infrastructure.adapters.client.dto.TechnologyClientProperties;
import io.github.resilience4j.bulkhead.annotation.Bulkhead;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import io.github.resilience4j.retry.annotation.Retry;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.client.reactive.ReactorClientHttpConnector;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;
import reactor.netty.http.client.HttpClient;

import java.time.Duration;
import java.util.List;
import java.util.Map;

@Component
@RequiredArgsConstructor
@Slf4j
public class TechnologyClientAdapter implements TechnologyClientPort {

    private final WebClient webClient;

    public TechnologyClientAdapter(
            WebClient.Builder baseWebClientBuilder,
            TechnologyClientProperties properties) {

        HttpClient httpClient = HttpClient.create()
                .responseTimeout(Duration.ofMillis(properties.getTimeoutMs()));

        this.webClient = baseWebClientBuilder
                .clientConnector(new ReactorClientHttpConnector(httpClient))
                .baseUrl(properties.getBaseUrl())
                .build();
    }

    @Override
    @CircuitBreaker(name = "technologyClient", fallbackMethod = "deleteTechnologiesFallback")
    @Retry(name = "technologyClientRetry")
    @Bulkhead(name = "technologyClientBulkhead")
    public Mono<Void> deleteTechnologiesByCapacities(List<Long> capacityIds) {
        return webClient.post()
                .uri("/tecnologias/eliminar-por-capacidades")
                .bodyValue(Map.of("ids", capacityIds))
                .retrieve()
                .bodyToMono(Void.class)
                .doOnSuccess(v ->
                        log.info("Technologies deleted for capacities {}", capacityIds))
                .doOnError(ex ->
                        log.error("Error deleting technologies for capacities {}", capacityIds, ex));
    }

    @SuppressWarnings("unused")
    private Mono<Void> deleteTechnologiesFallback(List<Long> capacityIds, Throwable ex) {
        log.warn("Fallback deleteTechnologiesByCapacities for capacities {} due to {}",
                capacityIds, ex.toString());
        return Mono.error(ex);
    }
}
