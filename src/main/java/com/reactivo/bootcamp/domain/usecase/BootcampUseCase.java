package com.reactivo.bootcamp.domain.usecase;

import com.reactivo.bootcamp.domain.api.BootcampServicePort;
import com.reactivo.bootcamp.domain.api.TransactionalPort;
import com.reactivo.bootcamp.domain.enums.TechnicalMessage;
import com.reactivo.bootcamp.domain.exceptions.BusinessException;
import com.reactivo.bootcamp.domain.model.Bootcamp;
import com.reactivo.bootcamp.domain.model.BootcampCapacity;
import com.reactivo.bootcamp.domain.model.BootcampIdCapacities;
import com.reactivo.bootcamp.domain.model.BootcampWithCapacities;
import com.reactivo.bootcamp.domain.model.CapacityWithTechnologies;
import com.reactivo.bootcamp.domain.model.PagedBootcampResponse;
import com.reactivo.bootcamp.domain.spi.BootcampCapacityClientPort;
import com.reactivo.bootcamp.domain.spi.BootcampPersistencePort;
import com.reactivo.bootcamp.domain.spi.TechnologyClientPort;
import com.reactivo.bootcamp.domain.utils.ValidationHelper;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;

public class BootcampUseCase implements BootcampServicePort {

    private final BootcampPersistencePort bootcampPersistencePort;
    private final BootcampCapacityClientPort bootcampCapacityClientPort;
    private final TechnologyClientPort technologyClientPort;
    private final TransactionalPort transactionalPort;

    public BootcampUseCase(BootcampPersistencePort bootcampPersistencePort,
                           BootcampCapacityClientPort bootcampCapacityClientPort,
                           TechnologyClientPort technologyClientPort,
                           TransactionalPort transactionalPort) {
        this.bootcampPersistencePort = bootcampPersistencePort;
        this.bootcampCapacityClientPort = bootcampCapacityClientPort;
        this.technologyClientPort = technologyClientPort;
        this.transactionalPort = transactionalPort;
    }

    @Override
    public Flux<Bootcamp> saveBootcamp(Flux<BootcampIdCapacities> bootcamps) {
        return bootcamps
                .flatMap(ValidationHelper::validateBootcamp)
                .switchIfEmpty(Mono.error(new BusinessException(TechnicalMessage.INVALID_REQUEST)))
                .filterWhen(bot ->
                        bootcampPersistencePort.existByName(bot.name())
                                .map(exists -> !exists)
                )
                .flatMap(bot -> transactionalPort.transactional(
                        bootcampPersistencePort.save(createBootcamp(bot))
                                .flatMap(saved -> saveCapacities(saved, bot.idCapacities())
                                        .thenReturn(saved)
                                        .onErrorResume(e -> rollback(saved)
                                                .then(Mono.error(new BusinessException(TechnicalMessage.CLIENTE_CAPACITY_FAILED))))
                                )
                ));
    }

    @Override
    public Mono<PagedBootcampResponse> findPagedBootcamps(int page, int size, String sortBy, boolean asc) {
        Mono<Long> totalItemsMono = bootcampPersistencePort.countAll();

        if ("count".equalsIgnoreCase(sortBy)) {
            return bootcampCapacityClientPort
                    .getBootcampIdGroupedCapacities(page, size, asc)
                    .flatMap(capMap -> {
                        if (capMap.isEmpty()) {
                            return totalItemsMono.map(total ->
                                    new PagedBootcampResponse(List.of(), page, size, total)
                            );
                        }

                        List<Long> orderedBootcampIds = capMap.entrySet().stream()
                                .sorted((e1, e2) -> {
                                    int cmp = Integer.compare(
                                            e1.getValue().size(),
                                            e2.getValue().size()
                                    );
                                    return asc ? cmp : -cmp;
                                })
                                .map(Map.Entry::getKey)
                                .toList();

                        return bootcampPersistencePort.findByIds(orderedBootcampIds)
                                .collectMap(Bootcamp::id)
                                .zipWith(totalItemsMono)
                                .map(tuple -> {
                                    Map<Long, Bootcamp> bootcampById = tuple.getT1();
                                    long totalItems = tuple.getT2();

                                    List<BootcampWithCapacities> items = orderedBootcampIds.stream()
                                            .map(id -> {
                                                Bootcamp bot = bootcampById.get(id);
                                                if (bot == null) return null;

                                                return new BootcampWithCapacities(
                                                        bot.id(),
                                                        bot.name(),
                                                        bot.description(),
                                                        bot.releaseDate(),
                                                        bot.duration(),
                                                        capMap.get(id)
                                                );
                                            })
                                            .filter(Objects::nonNull)
                                            .toList();

                                    return new PagedBootcampResponse(items, page, size, totalItems);
                                });
                    });
        }

        Flux<Bootcamp> bootcampFlux = bootcampPersistencePort.findAllPaged(page, size, "name", asc);

        return Mono.zip(bootcampFlux.collectList(), totalItemsMono)
                .flatMap(tuple -> {
                    List<Bootcamp> bootcamps = tuple.getT1();
                    long totalItems = tuple.getT2();

                    List<Long> bootcampIds = bootcamps.stream()
                            .map(Bootcamp::id)
                            .toList();

                    return bootcampCapacityClientPort.findCapacitiesByBootcampIds(bootcampIds)
                            .map(capMap -> buildResponsePagedBootcampResponse(bootcamps, bootcampIds, capMap, page, size, totalItems));
                });
    }

    @Override
    public Mono<Void> deleteBootcamp(Long bootcampId) {
        return bootcampCapacityClientPort.deleteCapacitiesByBootcamp(bootcampId)
                .flatMap(capacityIds ->
                        technologyClientPort.deleteTechnologiesByCapacities(capacityIds)
                                .thenReturn(capacityIds)
                )
                .flatMap(capacityIds ->
                        bootcampPersistencePort.deleteById(bootcampId)
                );
    }

    @Override
    public Flux<Bootcamp> findBootcampsByIds(List<Long> ids) {
        if (ids == null) {
            return Flux.error(new BusinessException(TechnicalMessage.INVALID_REQUEST));
        }
        if (ids.isEmpty()) {
            return Flux.empty();
        }
        return bootcampPersistencePort.findByIds(ids);
    }

    private Mono<Void> saveCapacities(Bootcamp bootcamp, List<Long> capIds) {
        return bootcampCapacityClientPort.saveAll(
                Flux.fromIterable(capIds)
                        .map(idCap -> new BootcampCapacity(idCap, bootcamp.id()))
        );
    }

    private Mono<Void> rollback(Bootcamp capacity) {
        return bootcampPersistencePort.deleteById(capacity.id());
    }

    private Bootcamp createBootcamp(BootcampIdCapacities bot) {
        return new Bootcamp(null, bot.name(), bot.description(), bot.releaseDate(), bot.duration());
    }

    private PagedBootcampResponse buildResponsePagedBootcampResponse(List<Bootcamp> bootcamps,
                                                                     List<Long> orderedBootcampIds,
                                                                     Map<Long, List<CapacityWithTechnologies>> capacityWithTechnologies,
                                                                     int page,
                                                                     int size,
                                                                     long totalItems) {
        List<BootcampWithCapacities> items = new ArrayList<>();
        for (Long bootcampId : orderedBootcampIds) {
            Bootcamp bot = bootcamps.stream()
                    .filter(b -> b.id().equals(bootcampId))
                    .findFirst()
                    .orElseThrow();

            List<CapacityWithTechnologies> caps = capacityWithTechnologies.getOrDefault(bootcampId, Collections.emptyList())
                    .stream()
                    .sorted(Comparator.comparing(CapacityWithTechnologies::id))
                    .toList();

            items.add(new BootcampWithCapacities(bot.id(), bot.name(), bot.description(), bot.releaseDate(), bot.duration(), caps));
        }

        return new PagedBootcampResponse(items, page, size, totalItems);
    }

}
