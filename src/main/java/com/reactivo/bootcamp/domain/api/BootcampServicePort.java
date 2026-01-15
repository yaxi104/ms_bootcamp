package com.reactivo.bootcamp.domain.api;

import com.reactivo.bootcamp.domain.model.Bootcamp;
import com.reactivo.bootcamp.domain.model.BootcampIdCapacities;
import com.reactivo.bootcamp.domain.model.PagedBootcampResponse;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.List;

public interface BootcampServicePort {
    Flux<Bootcamp> saveBootcamp(Flux<BootcampIdCapacities> bootcampIdCapacitiesFlux);

    Mono<PagedBootcampResponse> findPagedBootcamps(int page, int size, String sortBy, boolean asc);

    Mono<Void> deleteBootcamp(Long bootcampId);

    Flux<Bootcamp> findBootcampsByIds(List<Long> ids);
}
