package com.reactivo.bootcamp.application.config;

import com.reactivo.bootcamp.domain.api.BootcampServicePort;
import com.reactivo.bootcamp.domain.api.TransactionalPort;
import com.reactivo.bootcamp.domain.spi.BootcampCapacityClientPort;
import com.reactivo.bootcamp.domain.spi.BootcampPersistencePort;
import com.reactivo.bootcamp.domain.usecase.BootcampUseCase;
import com.reactivo.bootcamp.infrastructure.adapters.client.BootcampCapacityClientAdapter;
import com.reactivo.bootcamp.infrastructure.adapters.configuration.TransactionalPortSpring;
import com.reactivo.bootcamp.infrastructure.adapters.persistence.bootcamp.BootcampPersistenceAdapter;
import com.reactivo.bootcamp.infrastructure.adapters.persistence.bootcamp.mapper.BootcampEntityMapper;
import com.reactivo.bootcamp.infrastructure.adapters.persistence.bootcamp.repository.BootcampRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.r2dbc.core.DatabaseClient;
import org.springframework.transaction.reactive.TransactionalOperator;
import org.springframework.web.reactive.function.client.WebClient;

@Configuration
@RequiredArgsConstructor
public class UseCasesConfig {

    private final BootcampRepository bootcampRepository;
    private final BootcampEntityMapper bootcampEntityMapper;
    private final WebClient bootcampCapacityWebClient;
    private final TransactionalOperator transactionalOperator;
    private final DatabaseClient databaseClient;

    @Bean
    public BootcampPersistencePort bootcampPersistencePort() {
        return new BootcampPersistenceAdapter(bootcampRepository, bootcampEntityMapper, databaseClient);
    }

    @Bean
    public BootcampCapacityClientPort bootcampCapacityClientPort() {
        return new BootcampCapacityClientAdapter(bootcampCapacityWebClient);
    }

    @Bean
    public TransactionalPort transactionalPort() {
        return new TransactionalPortSpring(transactionalOperator);
    }

    @Bean
    public BootcampServicePort capacityServicePort(BootcampPersistencePort bootcampPersistencePort,
                                                   BootcampCapacityClientPort bootcampCapacityClientPort,
                                                   TransactionalPort transactionalPort) {
        return new BootcampUseCase(bootcampPersistencePort, bootcampCapacityClientPort, transactionalPort);
    }
}
