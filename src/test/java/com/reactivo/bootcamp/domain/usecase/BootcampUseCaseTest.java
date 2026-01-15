package com.reactivo.bootcamp.domain.usecase;

import com.reactivo.bootcamp.domain.api.TransactionalPort;
import com.reactivo.bootcamp.domain.enums.TechnicalMessage;
import com.reactivo.bootcamp.domain.exceptions.BusinessException;
import com.reactivo.bootcamp.domain.model.Bootcamp;
import com.reactivo.bootcamp.domain.model.BootcampIdCapacities;
import com.reactivo.bootcamp.domain.model.BootcampWithCapacities;
import com.reactivo.bootcamp.domain.model.CapacityWithTechnologies;
import com.reactivo.bootcamp.domain.spi.BootcampCapacityClientPort;
import com.reactivo.bootcamp.domain.spi.BootcampPersistencePort;
import com.reactivo.bootcamp.domain.spi.TechnologyClientPort;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.time.LocalDateTime;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class BootcampUseCaseTest {

    @Mock
    private BootcampPersistencePort bootcampPersistencePort;

    @Mock
    private BootcampCapacityClientPort capacityBootcampClientPort;

    @Mock
    private TechnologyClientPort technologyClientPort;

    @Mock
    private TransactionalPort transactionalPort;

    private BootcampUseCase useCase;

    @BeforeEach
    void setUp() {
        useCase = new BootcampUseCase(
                bootcampPersistencePort,
                capacityBootcampClientPort,
                technologyClientPort,
                transactionalPort
        );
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

    @Test
    void findPagedBootcampssortByCountAscTest() {
        int page = 0;
        int size = 10;

        Bootcamp b1 = new Bootcamp(1L, "Bootcamp 1", "Desc", LocalDateTime.now(), 10);
        Bootcamp b2 = new Bootcamp(2L, "Bootcamp 2", "Desc", LocalDateTime.now(), 10);
        Bootcamp b3 = new Bootcamp(3L, "Bootcamp 3", "Desc", LocalDateTime.now(), 10);

        Map<Long, List<CapacityWithTechnologies>> capMap = new LinkedHashMap<>();
        capMap.put(1L, List.of(
                new CapacityWithTechnologies(1L, "C1", "D1", List.of())
        ));
        capMap.put(3L, List.of(
                new CapacityWithTechnologies(2L, "C2", "D2", List.of()),
                new CapacityWithTechnologies(3L, "C3", "D3", List.of())
        ));
        capMap.put(2L, List.of(
                new CapacityWithTechnologies(4L, "C4", "D4", List.of()),
                new CapacityWithTechnologies(5L, "C5", "D5", List.of()),
                new CapacityWithTechnologies(6L, "C6", "D6", List.of())
        ));

        when(capacityBootcampClientPort.getBootcampIdGroupedCapacities(page, size, true))
                .thenReturn(Mono.just(capMap));

        when(bootcampPersistencePort.findByIds(any()))
                .thenReturn(Flux.just(b1, b2, b3));

        when(bootcampPersistencePort.countAll())
                .thenReturn(Mono.just(3L));

        StepVerifier.create(useCase.findPagedBootcamps(page, size, "count", true))
                .assertNext(response -> {
                    List<BootcampWithCapacities> items = response.getItems();

                    assertEquals(1L, items.get(0).id());
                    assertEquals(3L, items.get(1).id());
                    assertEquals(2L, items.get(2).id());
                })
                .verifyComplete();

    }

    @Test
    void findPagedBootcampsSortByCountDescTest() {
        int page = 0;
        int size = 10;

        Bootcamp b1 = new Bootcamp(1L, "Bootcamp 1", "Desc", LocalDateTime.now(), 10);
        Bootcamp b2 = new Bootcamp(2L, "Bootcamp 2", "Desc", LocalDateTime.now(), 10);
        Bootcamp b3 = new Bootcamp(3L, "Bootcamp 3", "Desc", LocalDateTime.now(), 10);

        Map<Long, List<CapacityWithTechnologies>> capMap = new LinkedHashMap<>();
        capMap.put(1L, List.of(
                new CapacityWithTechnologies(1L, "C1", "D1", List.of())
        ));
        capMap.put(3L, List.of(
                new CapacityWithTechnologies(2L, "C2", "D2", List.of()),
                new CapacityWithTechnologies(3L, "C3", "D3", List.of())
        ));
        capMap.put(2L, List.of(
                new CapacityWithTechnologies(4L, "C4", "D4", List.of()),
                new CapacityWithTechnologies(5L, "C5", "D5", List.of()),
                new CapacityWithTechnologies(6L, "C6", "D6", List.of())
        ));

        when(capacityBootcampClientPort.getBootcampIdGroupedCapacities(page, size, false))
                .thenReturn(Mono.just(capMap));
        when(bootcampPersistencePort.findByIds(any()))
                .thenReturn(Flux.just(b1, b2, b3));
        when(bootcampPersistencePort.countAll())
                .thenReturn(Mono.just(3L));

        StepVerifier.create(useCase.findPagedBootcamps(page, size, "count", false))
                .assertNext(response -> {
                    List<BootcampWithCapacities> items = response.getItems();

                    assertEquals(3, items.size());
                    assertEquals(2L, items.get(0).id());
                    assertEquals(3L, items.get(1).id());
                    assertEquals(1L, items.get(2).id());
                })
                .verifyComplete();
    }

    @Test
    void findPagedBootcampsSortByNameAscTest() {
        int page = 0;
        int size = 10;
        boolean asc = true;

        Bootcamp b1 = new Bootcamp(1L, "Alpha", "Desc", LocalDateTime.now(), 10);
        Bootcamp b2 = new Bootcamp(2L, "Beta", "Desc", LocalDateTime.now(), 20);

        List<Bootcamp> bootcamps = List.of(b1, b2);

        Map<Long, List<CapacityWithTechnologies>> capMap = Map.of(
                1L, List.of(
                        new CapacityWithTechnologies(1L, "C1", "D1", List.of())
                ),
                2L, List.of(
                        new CapacityWithTechnologies(2L, "C2", "D2", List.of()),
                        new CapacityWithTechnologies(3L, "C3", "D3", List.of())
                )
        );

        when(bootcampPersistencePort.findAllPaged(page, size, "name", asc))
                .thenReturn(Flux.fromIterable(bootcamps));

        when(bootcampPersistencePort.countAll())
                .thenReturn(Mono.just(2L));

        when(capacityBootcampClientPort.findCapacitiesByBootcampIds(List.of(1L, 2L)))
                .thenReturn(Mono.just(capMap));

        StepVerifier.create(useCase.findPagedBootcamps(page, size, "name", asc))
                .assertNext(response -> {
                    List<BootcampWithCapacities> items = response.getItems();

                    assertEquals(2, items.size());

                    assertEquals(1L, items.get(0).id());
                    assertEquals("Alpha", items.get(0).name());
                    assertEquals(1, items.get(0).capacities().size());

                    assertEquals(2L, items.get(1).id());
                    assertEquals("Beta", items.get(1).name());
                    assertEquals(2, items.get(1).capacities().size());
                })
                .verifyComplete();
    }

    @Test
    void findPagedBootcampsSortByNameDescTest() {
        int page = 0;
        int size = 10;
        boolean asc = false;

        Bootcamp b1 = new Bootcamp(2L, "Beta", "Desc", LocalDateTime.now(), 20);
        Bootcamp b2 = new Bootcamp(1L, "Alpha", "Desc", LocalDateTime.now(), 10);

        List<Bootcamp> bootcamps = List.of(b1, b2);

        Map<Long, List<CapacityWithTechnologies>> capMap = Map.of(
                1L, List.of(
                        new CapacityWithTechnologies(1L, "C1", "D1", List.of())
                ),
                2L, List.of(
                        new CapacityWithTechnologies(2L, "C2", "D2", List.of())
                )
        );

        when(bootcampPersistencePort.findAllPaged(page, size, "name", asc))
                .thenReturn(Flux.fromIterable(bootcamps));

        when(bootcampPersistencePort.countAll())
                .thenReturn(Mono.just(2L));

        when(capacityBootcampClientPort.findCapacitiesByBootcampIds(List.of(2L, 1L)))
                .thenReturn(Mono.just(capMap));

        StepVerifier.create(useCase.findPagedBootcamps(page, size, "name", asc))
                .assertNext(response -> {
                    List<BootcampWithCapacities> items = response.getItems();

                    assertEquals(2, items.size());

                    assertEquals(2L, items.get(0).id());
                    assertEquals("Beta", items.get(0).name());

                    assertEquals(1L, items.get(1).id());
                    assertEquals("Alpha", items.get(1).name());
                })
                .verifyComplete();
    }

    @Test
    void deleteBootcampSuccessTest() {
        Long bootcampId = 1L;
        List<Long> capacityIds = List.of(10L, 20L);

        when(capacityBootcampClientPort.deleteCapacitiesByBootcamp(bootcampId))
                .thenReturn(Mono.just(capacityIds));
        when(technologyClientPort.deleteTechnologiesByCapacities(capacityIds))
                .thenReturn(Mono.empty());
        when(bootcampPersistencePort.deleteById(bootcampId))
                .thenReturn(Mono.empty());

        StepVerifier.create(useCase.deleteBootcamp(bootcampId))
                .verifyComplete();

        verify(capacityBootcampClientPort).deleteCapacitiesByBootcamp(bootcampId);
        verify(technologyClientPort).deleteTechnologiesByCapacities(capacityIds);
        verify(bootcampPersistencePort).deleteById(bootcampId);
    }

    @Test
    void deleteBootcampFailsOnCapacityDeleteTest() {
        Long bootcampId = 1L;
        RuntimeException error = new RuntimeException("DB error");

        when(capacityBootcampClientPort.deleteCapacitiesByBootcamp(bootcampId))
                .thenReturn(Mono.error(error));

        StepVerifier.create(useCase.deleteBootcamp(bootcampId))
                .expectErrorMatches(ex -> ex.equals(error))
                .verify();

        verify(capacityBootcampClientPort).deleteCapacitiesByBootcamp(bootcampId);
        verifyNoInteractions(technologyClientPort);
        verifyNoInteractions(bootcampPersistencePort);
    }

    @Test
    void deleteBootcampFailsOnTechnologyDeleteTest() {
        Long bootcampId = 1L;
        List<Long> capacityIds = List.of(10L, 20L);
        RuntimeException error = new RuntimeException("Tech deletion error");

        when(capacityBootcampClientPort.deleteCapacitiesByBootcamp(bootcampId))
                .thenReturn(Mono.just(capacityIds));
        when(technologyClientPort.deleteTechnologiesByCapacities(capacityIds))
                .thenReturn(Mono.error(error));

        StepVerifier.create(useCase.deleteBootcamp(bootcampId))
                .expectErrorMatches(ex -> ex.equals(error))
                .verify();

        verify(capacityBootcampClientPort).deleteCapacitiesByBootcamp(bootcampId);
        verify(technologyClientPort).deleteTechnologiesByCapacities(capacityIds);
        verifyNoInteractions(bootcampPersistencePort);
    }

    @Test
    void findBootcampsByIdsNullInputTest() {
        StepVerifier.create(useCase.findBootcampsByIds(null))
                .expectErrorMatches(ex -> ex instanceof BusinessException &&
                        ((BusinessException) ex).getTechnicalMessage() == TechnicalMessage.INVALID_REQUEST)
                .verify();
    }

    @Test
    void findBootcampsByIdsEmptyListTest() {
        StepVerifier.create(useCase.findBootcampsByIds(List.of()))
                .expectNextCount(0)
                .verifyComplete();
    }

    @Test
    void findBootcampsByIdsSuccessTest() {
        List<Long> ids = List.of(1L, 2L);
        Bootcamp b1 = new Bootcamp(1L, "B1", "Desc1", LocalDateTime.now(), 10);
        Bootcamp b2 = new Bootcamp(2L, "B2", "Desc2", LocalDateTime.now(), 20);

        when(bootcampPersistencePort.findByIds(ids)).thenReturn(Flux.just(b1, b2));

        StepVerifier.create(useCase.findBootcampsByIds(ids))
                .expectNext(b1, b2)
                .verifyComplete();

        verify(bootcampPersistencePort).findByIds(ids);
    }

    @Test
    void saveBootcampEmptyFluxTest() {
        StepVerifier.create(useCase.saveBootcamp(Flux.empty()))
                .expectError(BusinessException.class)
                .verify();
    }

    @Test
    void findPagedBootcampsEmptyCapMapTest() {
        int page = 0, size = 10;

        when(capacityBootcampClientPort.getBootcampIdGroupedCapacities(page, size, true))
                .thenReturn(Mono.just(Collections.emptyMap()));
        when(bootcampPersistencePort.countAll()).thenReturn(Mono.just(0L));

        StepVerifier.create(useCase.findPagedBootcamps(page, size, "count", true))
                .assertNext(response -> {
                    assertTrue(response.getItems().isEmpty());
                    assertEquals(0, response.getTotalItems());
                })
                .verifyComplete();
    }
}
