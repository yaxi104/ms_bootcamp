package com.reactivo.bootcamp.domain.api;

import com.reactivo.bootcamp.domain.model.Bootcamp;
import com.reactivo.bootcamp.domain.model.BootcampIdCapacities;
import reactor.core.publisher.Flux;

public interface BootcampServicePort {
    Flux<Bootcamp> saveBootcamp(Flux<BootcampIdCapacities> capacities);
}
