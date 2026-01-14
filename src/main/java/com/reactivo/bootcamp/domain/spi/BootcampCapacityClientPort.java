package com.reactivo.bootcamp.domain.spi;

import com.reactivo.bootcamp.domain.model.BootcampCapacity;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

public interface BootcampCapacityClientPort {

    Mono<Void> saveAll(Flux<BootcampCapacity> capacities);

}
