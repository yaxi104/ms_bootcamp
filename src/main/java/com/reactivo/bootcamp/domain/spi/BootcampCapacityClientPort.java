package com.reactivo.bootcamp.domain.spi;

import com.reactivo.bootcamp.domain.model.BootcampCapacity;
import com.reactivo.bootcamp.domain.model.CapacityWithTechnologies;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.List;
import java.util.Map;

public interface BootcampCapacityClientPort {

    Mono<Void> saveAll(Flux<BootcampCapacity> capacities);

    Mono<Map<Long, List<CapacityWithTechnologies>>> findCapacitiesByBootcampIds(List<Long> bootcampIds);

    Mono<Map<Long, List<CapacityWithTechnologies>>> getBootcampIdGroupedCapacities(int page, int size, boolean asc);

    Mono<List<Long>> deleteCapacitiesByBootcamp(Long bootcampId);
}
