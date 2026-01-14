package com.reactivo.bootcamp.infrastructure.adapters.persistence.bootcamp.repository;

import com.reactivo.bootcamp.infrastructure.adapters.persistence.bootcamp.entity.BootcampEntity;
import org.springframework.data.r2dbc.repository.Query;
import org.springframework.data.repository.reactive.ReactiveCrudRepository;
import org.springframework.stereotype.Repository;
import reactor.core.publisher.Mono;

@Repository
public interface
BootcampRepository extends ReactiveCrudRepository<BootcampEntity, Long> {
    Mono<Boolean> existsByName(String name);

    @Query("SELECT COUNT(*) FROM BOOTCAMPS.BOOTCAMP")
    Mono<Long> countAll();
}
