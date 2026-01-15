package com.reactivo.bootcamp.domain.spi;

import reactor.core.publisher.Mono;

import java.util.List;

public interface TechnologyClientPort {

    Mono<Void> deleteTechnologiesByCapacities(List<Long> capacityIds);
}
