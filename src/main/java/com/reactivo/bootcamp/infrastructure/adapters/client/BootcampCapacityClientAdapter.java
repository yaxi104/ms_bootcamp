package com.reactivo.bootcamp.infrastructure.adapters.client;

import com.reactivo.bootcamp.domain.model.BootcampCapacity;
import com.reactivo.bootcamp.domain.model.CapacityWithTechnologies;
import com.reactivo.bootcamp.domain.spi.BootcampCapacityClientPort;
import com.reactivo.bootcamp.infrastructure.adapters.client.dto.BootcampCapacityClientProperties;
import com.reactivo.bootcamp.infrastructure.adapters.client.dto.BootcampCapacityDTO;
import io.github.resilience4j.bulkhead.annotation.Bulkhead;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import io.github.resilience4j.retry.annotation.Retry;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.client.reactive.ReactorClientHttpConnector;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.netty.http.client.HttpClient;

import java.time.Duration;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Component
@RequiredArgsConstructor
@Slf4j
public class BootcampCapacityClientAdapter implements BootcampCapacityClientPort {

    private final WebClient webClient;

    public BootcampCapacityClientAdapter(WebClient.Builder baseWebClientBuilder, BootcampCapacityClientProperties properties) {

        HttpClient httpClient = HttpClient.create()
                .responseTimeout(Duration.ofMillis(properties.getTimeoutMs()));

        this.webClient = baseWebClientBuilder
                .clientConnector(new ReactorClientHttpConnector(httpClient))
                .baseUrl(properties.getBaseUrl())
                .build();
    }

    @Override
    @CircuitBreaker(name = "bootcampCapacity", fallbackMethod = "fallback")
    @Retry(name = "bootcampCapacityRetry")
    @Bulkhead(name = "bootcampCapacityBulkhead")
    public Mono<Void> saveAll(Flux<BootcampCapacity> capacities) {
        return webClient.post()
                .uri("/bootcamp-capacidad")
                .header(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE)
                .body(toDTO(capacities), BootcampCapacityDTO.class)
                .retrieve()
                .bodyToMono(Void.class)
                .doOnSuccess(v -> log.info("Capacity bootcamps saved"))
                .doOnError(e -> log.error("Error saving capacity bootcamps", e));
    }

    @Override
    @CircuitBreaker(name = "bootcampCapacity", fallbackMethod = "findCapacitiesFallback")
    @Retry(name = "bootcampCapacityRetry")
    @Bulkhead(name = "bootcampCapacityBulkhead")
    public Mono<Map<Long, List<CapacityWithTechnologies>>> findCapacitiesByBootcampIds(List<Long> bootcampIds) {
        return webClient.post()
                .uri("/capacidades/bootcamps")
                .header(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE)
                .bodyValue(Map.of("bootcampIds", bootcampIds))
                .retrieve()
                .bodyToMono(new ParameterizedTypeReference<Map<Long, List<CapacityWithTechnologies>>>() {
                })
                .map(map -> map.entrySet().stream()
                        .collect(Collectors.toMap(
                                Map.Entry::getKey,
                                e -> e.getValue().stream()
                                        .map(c -> new CapacityWithTechnologies(c.id(), c.name(), c.description(), c.technologies()))
                                        .toList()
                        )));
    }

    @Override
    @CircuitBreaker(name = "bootcampCapacity", fallbackMethod = "getGroupedCapacitiesFallback")
    @Retry(name = "bootcampCapacityRetry")
    @Bulkhead(name = "bootcampCapacityBulkhead")
    public Mono<Map<Long, List<CapacityWithTechnologies>>> getBootcampIdGroupedCapacities(int page, int size, boolean asc) {
        return webClient.get()
                .uri(uriBuilder -> uriBuilder
                        .path("/bootcamp-capacidades")
                        .queryParam("page", page)
                        .queryParam("size", size)
                        .queryParam("asc", asc)
                        .build()
                )
                .retrieve()
                .bodyToMono(new ParameterizedTypeReference<Map<Long, List<CapacityWithTechnologies>>>() {
                })
                .map(map -> map.entrySet().stream()
                        .collect(Collectors.toMap(
                                Map.Entry::getKey,
                                e -> e.getValue().stream()
                                        .map(c -> new CapacityWithTechnologies(c.id(), c.name(), c.description(), c.technologies()))
                                        .toList()
                        ))
                );
    }

    @Override
    @CircuitBreaker(name = "bootcampCapacity", fallbackMethod = "deleteCapacitiesFallback")
    @Retry(name = "bootcampCapacityRetry")
    @Bulkhead(name = "bootcampCapacityBulkhead")
    public Mono<List<Long>> deleteCapacitiesByBootcamp(Long bootcampId) {
        return webClient.delete()
                .uri("/capacidades/eliminar-por-bootcamp/{bootcampId}", bootcampId)
                .retrieve()
                .bodyToMono(new ParameterizedTypeReference<List<Long>>() {
                })
                .doOnSuccess(ids ->
                        log.info("Capacities deleted for bootcamp {}: {}", bootcampId, ids))
                .doOnError(ex ->
                        log.error("Error deleting capacities for bootcamp {}", bootcampId, ex));
    }

    @SuppressWarnings("unused")
    private Mono<Void> fallback(Flux<BootcampCapacity> capacities, Throwable ex) {
        log.warn("Fallback executed for bootcampCapacityClient due to: {}", ex.toString());
        return Mono.error(ex);
    }

    @SuppressWarnings("unused")
    private Mono<Map<Long, List<CapacityWithTechnologies>>> findCapacitiesFallback(List<Long> bootcampIds, Throwable ex) {
        log.warn("Fallback executed for findCapacitiesByBootcampIds due to: {}", ex.toString());
        return Mono.just(Collections.emptyMap());
    }

    @SuppressWarnings("unused")
    private Mono<Map<Long, List<CapacityWithTechnologies>>> getGroupedCapacitiesFallback(int page, int size, boolean asc, Throwable ex) {
        log.warn("Fallback executed for getGroupedCapacitiesFallback due to: {}", ex.toString());
        return Mono.just(Collections.emptyMap());
    }

    @SuppressWarnings("unused")
    private Mono<List<Long>> deleteCapacitiesFallback(Long bootcampId, Throwable ex) {
        log.warn("Fallback deleteCapacitiesByBootcamp for bootcampId {} due to {}",
                bootcampId, ex.toString());
        return Mono.just(List.of());
    }

    private Flux<BootcampCapacityDTO> toDTO(Flux<BootcampCapacity> capacityFlux) {
        return capacityFlux.map(cap -> new BootcampCapacityDTO(
                cap.idCapacity(),
                cap.idBootcamp()
        ));
    }

}