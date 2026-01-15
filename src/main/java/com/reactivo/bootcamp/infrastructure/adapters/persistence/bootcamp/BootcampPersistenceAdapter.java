package com.reactivo.bootcamp.infrastructure.adapters.persistence.bootcamp;

import com.reactivo.bootcamp.domain.model.Bootcamp;
import com.reactivo.bootcamp.domain.spi.BootcampPersistencePort;
import com.reactivo.bootcamp.infrastructure.adapters.persistence.bootcamp.mapper.BootcampEntityMapper;
import com.reactivo.bootcamp.infrastructure.adapters.persistence.bootcamp.repository.BootcampRepository;
import lombok.AllArgsConstructor;
import org.springframework.r2dbc.core.DatabaseClient;
import org.springframework.transaction.annotation.Transactional;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.time.LocalDateTime;
import java.util.List;

@AllArgsConstructor
public class BootcampPersistenceAdapter implements BootcampPersistencePort {

    private final BootcampRepository bootcampRepository;
    private final BootcampEntityMapper bootcampEntityMapper;
    private final DatabaseClient databaseClient;

    @Override
    public Mono<Bootcamp> save(Bootcamp capacity) {
        return bootcampRepository.save(bootcampEntityMapper.toEntity(capacity))
                .map(bootcampEntityMapper::toModel);
    }

    @Override
    public Flux<Bootcamp> saveAll(List<Bootcamp> capacities) {
        return bootcampRepository.saveAll(
                        capacities.stream()
                                .map(bootcampEntityMapper::toEntity)
                                .toList()
                )
                .map(bootcampEntityMapper::toModel);
    }

    @Override
    public Mono<Boolean> existByName(String name) {
        return bootcampRepository.existsByName(name);
    }

    @Override
    @Transactional
    public Mono<Void> deleteById(Long id) {
        return bootcampRepository.deleteById(id);
    }

    @Override
    public Mono<Long> countAll() {
        return bootcampRepository.countAll();
    }

    @Override
    public Flux<Bootcamp> findAllPaged(int page, int size, String sortBy, boolean asc) {
        int offset = page * size;

        String order = "ASC";
        if (!asc) order = "DESC";

        String query = "SELECT * FROM bootcamps.bootcamp ORDER BY " + sortBy + " " + order + " LIMIT " + size + " OFFSET " + offset;

        return databaseClient.sql(query)
                .map((row, meta) -> new Bootcamp(
                        row.get("id", Long.class),
                        row.get("name", String.class),
                        row.get("description", String.class),
                        row.get("release_date", LocalDateTime.class),
                        row.get("duration", Integer.class)
                ))
                .all();
    }

    @Override
    public Flux<Bootcamp> findByIds(List<Long> ids) {
        return databaseClient.sql("""
                            SELECT id, name, description, release_date, duration
                            FROM bootcamps.bootcamp
                            WHERE id IN (:ids)
                        """)
                .bind("ids", ids)
                .map((row, meta) -> new Bootcamp(
                        row.get("id", Long.class),
                        row.get("name", String.class),
                        row.get("description", String.class),
                        row.get("release_date", LocalDateTime.class),
                        row.get("duration", Integer.class)
                ))
                .all();
    }
}