package com.reactivo.bootcamp.infrastructure.adapters.client;

import com.reactivo.bootcamp.domain.model.BootcampCapacity;
import com.reactivo.bootcamp.domain.spi.BootcampCapacityClientPort;
import com.reactivo.bootcamp.infrastructure.adapters.client.dto.BootcampCapacityDTO;
import io.github.resilience4j.bulkhead.annotation.Bulkhead;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import io.github.resilience4j.retry.annotation.Retry;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

@Component
@RequiredArgsConstructor
@Slf4j
public class BootcampCapacityClientAdapter implements BootcampCapacityClientPort {

    private final WebClient bootcampCapacityWebClient;

    @Override
    @CircuitBreaker(name = "bootcampCapacity", fallbackMethod = "fallback")
    @Retry(name = "bootcampCapacityRetry")
    @Bulkhead(name = "bootcampCapacityBulkhead")
    public Mono<Void> saveAll(Flux<BootcampCapacity> capacities) {
        return bootcampCapacityWebClient.post()
                .uri("/bootcamp-capacidad")
                .header(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE)
                .body(toDTO(capacities), BootcampCapacityDTO.class)
                .retrieve()
                .bodyToMono(Void.class)
                .doOnSuccess(v -> log.info("Capacity technologies saved"))
                .doOnError(e -> log.error("Error saving capacity technologies", e));
    }

    @SuppressWarnings("unused")
    private Mono<Void> fallback(Flux<BootcampCapacity> technologies, Throwable ex) {
        log.warn("Fallback executed for CapacityTechnologyClient due to: {}", ex.toString());
        return Mono.error(ex);
    }

    private Flux<BootcampCapacityDTO> toDTO(Flux<BootcampCapacity> capacityFlux) {
        return capacityFlux.map(tech -> new BootcampCapacityDTO(
                tech.idCapacity(),
                tech.idBootcamp()
        ));
    }

}
