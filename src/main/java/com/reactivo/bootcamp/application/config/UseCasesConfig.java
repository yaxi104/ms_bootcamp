package com.reactivo.bootcamp.application.config;

import com.reactivo.bootcamp.domain.api.BootcampServicePort;
import com.reactivo.bootcamp.domain.api.TransactionalPort;
import com.reactivo.bootcamp.domain.spi.BootcampCapacityClientPort;
import com.reactivo.bootcamp.domain.spi.BootcampPersistencePort;
import com.reactivo.bootcamp.domain.spi.TechnologyClientPort;
import com.reactivo.bootcamp.domain.usecase.BootcampUseCase;
import com.reactivo.bootcamp.infrastructure.adapters.client.BootcampCapacityClientAdapter;
import com.reactivo.bootcamp.infrastructure.adapters.client.TechnologyClientAdapter;
import com.reactivo.bootcamp.infrastructure.adapters.client.dto.BootcampCapacityClientProperties;
import com.reactivo.bootcamp.infrastructure.adapters.client.dto.TechnologyClientProperties;
import com.reactivo.bootcamp.infrastructure.adapters.configuration.TransactionalPortSpring;
import com.reactivo.bootcamp.infrastructure.adapters.persistence.bootcamp.BootcampPersistenceAdapter;
import com.reactivo.bootcamp.infrastructure.adapters.persistence.bootcamp.mapper.BootcampEntityMapper;
import com.reactivo.bootcamp.infrastructure.adapters.persistence.bootcamp.repository.BootcampRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;
import org.springframework.r2dbc.core.DatabaseClient;
import org.springframework.transaction.reactive.TransactionalOperator;
import org.springframework.web.reactive.function.client.WebClient;

@Configuration
@RequiredArgsConstructor
public class UseCasesConfig {

    private final BootcampRepository bootcampRepository;
    private final BootcampEntityMapper bootcampEntityMapper;
    private final TransactionalOperator transactionalOperator;
    private final DatabaseClient databaseClient;

    private final BootcampCapacityClientProperties bootcampCapacityProperties;
    private final TechnologyClientProperties technologyProperties;

    @Bean
    @Primary
    public WebClient.Builder webClientBuilder() {
        return WebClient.builder();
    }

    @Bean
    public BootcampCapacityClientPort bootcampCapacityClientPort(WebClient.Builder webClientBuilder) {
        return new BootcampCapacityClientAdapter(webClientBuilder, bootcampCapacityProperties);
    }

    @Bean
    public TechnologyClientPort technologyClientPort(WebClient.Builder webClientBuilder) {
        return new TechnologyClientAdapter(webClientBuilder, technologyProperties);
    }

    @Bean
    public BootcampPersistencePort bootcampPersistencePort() {
        return new BootcampPersistenceAdapter(bootcampRepository, bootcampEntityMapper, databaseClient);
    }

    @Bean
    public TransactionalPort transactionalPort() {
        return new TransactionalPortSpring(transactionalOperator);
    }

    @Bean
    public BootcampServicePort bootcampServicePort(BootcampPersistencePort bootcampPersistencePort,
                                                   BootcampCapacityClientPort bootcampCapacityClientPort,
                                                   TechnologyClientPort technologyClientPort,
                                                   TransactionalPort transactionalPort) {
        return new BootcampUseCase(
                bootcampPersistencePort,
                bootcampCapacityClientPort,
                technologyClientPort,
                transactionalPort
        );
    }
}
