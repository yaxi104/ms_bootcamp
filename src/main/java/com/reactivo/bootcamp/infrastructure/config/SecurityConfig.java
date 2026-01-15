package com.reactivo.bootcamp.infrastructure.config;

import com.reactivo.bootcamp.infrastructure.adapters.security.JwtAuthenticationFilter;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.reactive.EnableWebFluxSecurity;
import org.springframework.security.config.web.server.SecurityWebFiltersOrder;
import org.springframework.security.config.web.server.ServerHttpSecurity;
import org.springframework.security.web.server.SecurityWebFilterChain;

import static com.reactivo.bootcamp.infrastructure.entrypoints.util.Constants.USER_ADMIN;
import static com.reactivo.bootcamp.infrastructure.entrypoints.util.Constants.USER_PERSON;

@EnableWebFluxSecurity
@Configuration
@RequiredArgsConstructor
public class SecurityConfig {

    private final JwtAuthenticationFilter jwtAuthenticationFilter;

    @Bean
    public SecurityWebFilterChain securityWebFilterChain(ServerHttpSecurity http) {

        return http
                .csrf(ServerHttpSecurity.CsrfSpec::disable)
                .authorizeExchange(exchanges -> exchanges
                        .pathMatchers("/public/**").permitAll()
                        .pathMatchers(HttpMethod.POST, "/bootcamps").hasRole(USER_ADMIN)
                        .pathMatchers(HttpMethod.GET, "/bootcamps/paginado").hasRole(USER_ADMIN)
                        .pathMatchers(HttpMethod.DELETE, "/bootcamp/{bootcampId}").hasRole(USER_ADMIN)
                        .pathMatchers(HttpMethod.POST, "/bootcamp/ids").hasRole(USER_PERSON)
                        .anyExchange().authenticated()
                )
                .addFilterAt(jwtAuthenticationFilter, SecurityWebFiltersOrder.AUTHENTICATION)
                .build();
    }
}
