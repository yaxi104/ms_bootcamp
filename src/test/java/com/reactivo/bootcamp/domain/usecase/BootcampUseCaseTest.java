package com.reactivo.bootcamp.domain.usecase;

import com.reactivo.bootcamp.domain.api.TransactionalPort;
import com.reactivo.bootcamp.domain.enums.TechnicalMessage;
import com.reactivo.bootcamp.domain.exceptions.BusinessException;
import com.reactivo.bootcamp.domain.model.Bootcamp;
import com.reactivo.bootcamp.domain.model.BootcampIdCapacities;
import com.reactivo.bootcamp.domain.spi.BootcampCapacityClientPort;
import com.reactivo.bootcamp.domain.spi.BootcampPersistencePort;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.time.LocalDateTime;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class BootcampUseCaseTest {

    @Mock
    private BootcampPersistencePort bootcampPersistencePort;

    @Mock
    private BootcampCapacityClientPort capacityBootcampClientPort;

    @Mock
    private TransactionalPort transactionalPort;

    private BootcampUseCase useCase;

    @BeforeEach
    void setUp() {
        useCase = new BootcampUseCase(bootcampPersistencePort, capacityBootcampClientPort, transactionalPort);
    }

    @Test
    void saveBootcampSuccessfulTest() {
        BootcampIdCapacities cap = new BootcampIdCapacities(
                "Bootcamp Alpha",
                "Learn Java",
                LocalDateTime.now().plusDays(1),
                30,
                List.of(1L, 2L, 3L)
        );

        Bootcamp saved = new Bootcamp(1L, cap.name(), cap.description(), cap.releaseDate(), cap.duration());

        when(bootcampPersistencePort.existByName(cap.name())).thenReturn(Mono.just(false));
        when(bootcampPersistencePort.save(any())).thenReturn(Mono.just(saved));
        when(capacityBootcampClientPort.saveAll(any())).thenReturn(Mono.empty());
        when(transactionalPort.transactional(any())).thenAnswer(invocation -> ((Mono<?>) invocation.getArgument(0)));

        StepVerifier.create(useCase.saveBootcamp(Flux.just(cap)))
                .expectNext(saved)
                .verifyComplete();

        verify(bootcampPersistencePort, times(1)).existByName(cap.name());
        verify(bootcampPersistencePort, times(1)).save(any());
        verify(capacityBootcampClientPort, times(1)).saveAll(any());
    }

    @Test
    void saveBootcampEmptyOrInvalidTest() {
        BootcampIdCapacities invalid = new BootcampIdCapacities(
                "", "desc", LocalDateTime.now().minusDays(1), -5, List.of()
        );

        StepVerifier.create(useCase.saveBootcamp(Flux.just(invalid)))
                .expectError(BusinessException.class)
                .verify();
    }

    @Test
    void saveBootcampDuplicateNameTest() {
        BootcampIdCapacities cap = new BootcampIdCapacities(
                "Bootcamp Alpha",
                "Learn Java",
                LocalDateTime.now().plusDays(1),
                30,
                List.of(1L, 2L, 3L)
        );

        when(bootcampPersistencePort.existByName(cap.name())).thenReturn(Mono.just(true));

        StepVerifier.create(useCase.saveBootcamp(Flux.just(cap)))
                .verifyComplete();

        verify(bootcampPersistencePort, times(1)).existByName(cap.name());
        verifyNoMoreInteractions(bootcampPersistencePort, capacityBootcampClientPort);
    }

    @Test
    void saveBootcampRollbackOnTechnologySaveTest() {
        BootcampIdCapacities cap = new BootcampIdCapacities(
                "Bootcamp Alpha",
                "Learn Java",
                LocalDateTime.now().plusDays(1),
                30,
                List.of(1L, 2L, 3L)
        );

        Bootcamp saved = new Bootcamp(1L, cap.name(), cap.description(), cap.releaseDate(), cap.duration());

        when(bootcampPersistencePort.existByName(cap.name())).thenReturn(Mono.just(false));
        when(bootcampPersistencePort.save(any())).thenReturn(Mono.just(saved));
        when(capacityBootcampClientPort.saveAll(any())).thenReturn(Mono.error(new RuntimeException("Tech save failed")));
        when(bootcampPersistencePort.deleteById(saved.id())).thenReturn(Mono.empty());
        when(transactionalPort.transactional(any())).thenAnswer(invocation -> ((Mono<?>) invocation.getArgument(0)));

        StepVerifier.create(useCase.saveBootcamp(Flux.just(cap)))
                .expectErrorMatches(e -> e instanceof BusinessException &&
                        ((BusinessException) e).getTechnicalMessage() == TechnicalMessage.CLIENTE_CAPACITY_FAILED)
                .verify();

        verify(bootcampPersistencePort, times(1)).deleteById(saved.id());
    }
}
