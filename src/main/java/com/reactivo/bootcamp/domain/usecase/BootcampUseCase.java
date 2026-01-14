package com.reactivo.bootcamp.domain.usecase;

import com.reactivo.bootcamp.domain.api.BootcampServicePort;
import com.reactivo.bootcamp.domain.api.TransactionalPort;
import com.reactivo.bootcamp.domain.enums.TechnicalMessage;
import com.reactivo.bootcamp.domain.exceptions.BusinessException;
import com.reactivo.bootcamp.domain.model.Bootcamp;
import com.reactivo.bootcamp.domain.model.BootcampCapacity;
import com.reactivo.bootcamp.domain.model.BootcampIdCapacities;
import com.reactivo.bootcamp.domain.spi.BootcampCapacityClientPort;
import com.reactivo.bootcamp.domain.spi.BootcampPersistencePort;
import com.reactivo.bootcamp.domain.utils.ValidationHelper;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.List;

public class BootcampUseCase implements BootcampServicePort {

    private final BootcampPersistencePort bootcampPersistencePort;
    private final BootcampCapacityClientPort capacityBootcampClientPort;
    private final TransactionalPort transactionalPort;

    public BootcampUseCase(BootcampPersistencePort bootcampPersistencePort,
                           BootcampCapacityClientPort capacityBootcampClientPort,
                           TransactionalPort transactionalPort) {
        this.bootcampPersistencePort = bootcampPersistencePort;
        this.capacityBootcampClientPort = capacityBootcampClientPort;
        this.transactionalPort = transactionalPort;
    }

    public Flux<Bootcamp> saveBootcamp(Flux<BootcampIdCapacities> capacities) {
        return capacities
                .flatMap(ValidationHelper::validateBootcamp)
                .switchIfEmpty(Mono.error(new BusinessException(TechnicalMessage.INVALID_REQUEST)))
                .filterWhen(cap ->
                        bootcampPersistencePort.existByName(cap.name())
                                .map(exists -> !exists)
                )
                .flatMap(cap -> transactionalPort.transactional(
                        bootcampPersistencePort.save(createCapacity(cap))
                                .flatMap(saved -> saveTechnologies(saved, cap.idCapacities())
                                        .thenReturn(saved)
                                        .onErrorResume(e -> rollback(saved)
                                                .then(Mono.error(new BusinessException(TechnicalMessage.CLIENTE_CAPACITY_FAILED))))
                                )
                ));
    }

    private Mono<Void> saveTechnologies(Bootcamp capacity, List<Long> techIds) {
        return capacityBootcampClientPort.saveAll(
                Flux.fromIterable(techIds)
                        .map(idTech -> new BootcampCapacity(idTech, capacity.id()))
        );
    }

    private Mono<Void> rollback(Bootcamp capacity) {
        return bootcampPersistencePort.deleteById(capacity.id());
    }

    private Bootcamp createCapacity(BootcampIdCapacities cap) {
        return new Bootcamp(null, cap.name(), cap.description(), cap.releaseDate(), cap.duration());
    }

}