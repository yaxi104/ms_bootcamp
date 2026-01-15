package com.reactivo.bootcamp.domain.spi;

import com.reactivo.bootcamp.domain.model.Bootcamp;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.List;

public interface BootcampPersistencePort {

    Mono<Bootcamp> save(Bootcamp bootcamp);

    Flux<Bootcamp> saveAll(List<Bootcamp> bootcamps);

    Mono<Boolean> existByName(String name);

    Mono<Void> deleteById(Long id);

    Mono<Long> countAll();

    Flux<Bootcamp> findAllPaged(int page, int size, String sortBy, boolean asc);

    Flux<Bootcamp> findByIds(List<Long> ids);
}

