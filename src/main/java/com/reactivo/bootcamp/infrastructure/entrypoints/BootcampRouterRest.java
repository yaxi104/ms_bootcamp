package com.reactivo.bootcamp.infrastructure.entrypoints;

import com.reactivo.bootcamp.infrastructure.entrypoints.handler.BootcampHandlerImpl;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.MediaType;
import org.springframework.web.reactive.function.server.RouterFunction;
import org.springframework.web.reactive.function.server.RouterFunctions;
import org.springframework.web.reactive.function.server.ServerResponse;

import static org.springframework.web.reactive.function.server.RequestPredicates.DELETE;
import static org.springframework.web.reactive.function.server.RequestPredicates.GET;
import static org.springframework.web.reactive.function.server.RequestPredicates.POST;
import static org.springframework.web.reactive.function.server.RequestPredicates.accept;

@Configuration
public class BootcampRouterRest {

    @Bean("bootcampRouter")
    public RouterFunction<ServerResponse> routerFunction(BootcampHandlerImpl bootcampHandler) {
        return RouterFunctions
                .route(POST("/bootcamps").and(accept(MediaType.APPLICATION_JSON)), bootcampHandler::createBootcamp)
                .andRoute(GET("/bootcamps/paginado").and(accept(MediaType.APPLICATION_JSON)), bootcampHandler::getPagedBootcamp)
                .andRoute(DELETE("/bootcamp/{bootcampId}").and(accept(MediaType.APPLICATION_JSON)), bootcampHandler::deleteBootcamp)
                .andRoute(POST("/bootcamp/ids").and(accept(MediaType.APPLICATION_JSON)), bootcampHandler::getBootcampsByIds);

    }
}

