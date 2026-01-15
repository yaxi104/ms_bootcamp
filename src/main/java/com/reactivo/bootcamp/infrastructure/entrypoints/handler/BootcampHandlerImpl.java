package com.reactivo.bootcamp.infrastructure.entrypoints.handler;

import com.reactivo.bootcamp.domain.api.BootcampServicePort;
import com.reactivo.bootcamp.domain.enums.TechnicalMessage;
import com.reactivo.bootcamp.domain.exceptions.BusinessException;
import com.reactivo.bootcamp.domain.exceptions.TechnicalException;
import com.reactivo.bootcamp.domain.model.BootcampIdCapacities;
import com.reactivo.bootcamp.infrastructure.entrypoints.dto.request.BootcampDTO;
import com.reactivo.bootcamp.infrastructure.entrypoints.dto.request.IdsRequest;
import com.reactivo.bootcamp.infrastructure.entrypoints.mapper.BootcampMapper;
import com.reactivo.bootcamp.infrastructure.entrypoints.util.ErrorDTO;
import com.reactivo.bootcamp.infrastructure.entrypoints.util.HandlerUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.server.ServerRequest;
import org.springframework.web.reactive.function.server.ServerResponse;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.List;
import java.util.Objects;

import static com.reactivo.bootcamp.infrastructure.entrypoints.util.Constants.AUTH_TOKEN;
import static com.reactivo.bootcamp.infrastructure.entrypoints.util.Constants.X_MESSAGE_ID;

@Component
@RequiredArgsConstructor
@Slf4j
public class BootcampHandlerImpl {

    private final BootcampServicePort bootcampServicePort;
    private final BootcampMapper bootcampMapper;
    private final HandlerUtils handlerUtils;

    public Mono<ServerResponse> createBootcamp(ServerRequest request) {
        String messageId = handlerUtils.getMessageId(request);
        String token = request.headers().firstHeader(HttpHeaders.AUTHORIZATION);

        Flux<BootcampIdCapacities> bootcampFlux =
                request.bodyToFlux(BootcampDTO.class)
                        .map(bootcampMapper::toDomain)
                        .filter(Objects::nonNull);

        return bootcampServicePort.saveBootcamp(bootcampFlux)
                .collectList()
                .flatMap(savedBootcamp -> {
                    if (savedBootcamp.isEmpty()) {
                        return handlerUtils.buildErrorResponse(
                                HttpStatus.BAD_REQUEST,
                                messageId,
                                TechnicalMessage.INVALID_PARAMETERS,
                                List.of(ErrorDTO.builder()
                                        .code(TechnicalMessage.INVALID_PARAMETERS.getCode())
                                        .message("No capacities were saved")
                                        .build()));
                    }

                    return ServerResponse.status(HttpStatus.CREATED)
                            .contentType(MediaType.APPLICATION_JSON)
                            .bodyValue(savedBootcamp);
                })
                .contextWrite(ctx -> {
                    if (messageId != null) {
                        ctx = ctx.put(X_MESSAGE_ID, messageId);
                    }
                    if (token != null) {
                        ctx = ctx.put(AUTH_TOKEN, token);
                    }
                    return ctx;
                })
                .doOnSuccess(v ->
                        log.info("Bootcamp created successfully. messageId={}", messageId))
                .doOnError(ex ->
                        log.error("Error creating Bootcamp. messageId={}", messageId, ex))
                .onErrorResume(BusinessException.class, ex ->
                        handlerUtils.buildErrorResponse(
                                HttpStatus.BAD_REQUEST,
                                messageId,
                                ex.getTechnicalMessage(),
                                List.of(ErrorDTO.builder()
                                        .code(ex.getTechnicalMessage().getCode())
                                        .message(ex.getTechnicalMessage().getMessage())
                                        .param(ex.getTechnicalMessage().getParam())
                                        .build())))
                .onErrorResume(TechnicalException.class, ex ->
                        handlerUtils.buildErrorResponse(
                                HttpStatus.INTERNAL_SERVER_ERROR,
                                messageId,
                                ex.getTechnicalMessage(),
                                List.of(ErrorDTO.builder()
                                        .code(ex.getTechnicalMessage().getCode())
                                        .message(ex.getTechnicalMessage().getMessage())
                                        .param(ex.getTechnicalMessage().getParam())
                                        .build())))
                .onErrorResume(ex ->
                        handlerUtils.buildErrorResponse(
                                HttpStatus.INTERNAL_SERVER_ERROR,
                                messageId,
                                TechnicalMessage.INTERNAL_ERROR,
                                List.of(ErrorDTO.builder()
                                        .code(TechnicalMessage.INTERNAL_ERROR.getCode())
                                        .message(TechnicalMessage.INTERNAL_ERROR.getMessage())
                                        .build())));
    }

    public Mono<ServerResponse> getPagedBootcamp(ServerRequest request) {
        String messageId = handlerUtils.getMessageId(request);
        String token = request.headers().firstHeader(HttpHeaders.AUTHORIZATION);

        int page = Integer.parseInt(request.queryParam("page").orElse("0"));
        int size = Integer.parseInt(request.queryParam("size").orElse("10"));
        String sortBy = request.queryParam("sortBy").orElse("name");
        boolean asc = Boolean.parseBoolean(request.queryParam("asc").orElse("true"));

        return bootcampServicePort.findPagedBootcamps(page, size, sortBy, asc)
                .flatMap(pagedResponse -> ServerResponse.ok()
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("X-Message-Id", messageId)
                        .bodyValue(pagedResponse))
                .contextWrite(ctx -> {
                    if (messageId != null) ctx = ctx.put(X_MESSAGE_ID, messageId);
                    if (token != null) ctx = ctx.put(AUTH_TOKEN, token);
                    return ctx;
                })
                .doOnSuccess(v -> log.info("Fetched paged capacities successfully. page={}, size={}, sortBy={}, asc={}, messageId={}", page, size, sortBy, asc, messageId))
                .doOnError(ex -> log.error("Error fetching paged capacities. messageId={}", messageId, ex))
                .onErrorResume(ex ->
                        handlerUtils.buildErrorResponse(HttpStatus.INTERNAL_SERVER_ERROR, messageId,
                                TechnicalMessage.INTERNAL_ERROR,
                                List.of(ErrorDTO.builder()
                                        .code(TechnicalMessage.INTERNAL_ERROR.getCode())
                                        .message(TechnicalMessage.INTERNAL_ERROR.getMessage())
                                        .build())));
    }

    public Mono<ServerResponse> deleteBootcamp(ServerRequest request) {
        String messageId = handlerUtils.getMessageId(request);
        String token = request.headers().firstHeader(HttpHeaders.AUTHORIZATION);

        Long bootcampId = Long.valueOf(request.pathVariable("bootcampId"));

        return bootcampServicePort.deleteBootcamp(bootcampId)
                .then(ServerResponse.noContent().build())
                .contextWrite(ctx -> {
                    if (messageId != null) ctx = ctx.put(X_MESSAGE_ID, messageId);
                    if (token != null) ctx = ctx.put(AUTH_TOKEN, token);
                    return ctx;
                })
                .onErrorResume(BusinessException.class, ex ->
                        handlerUtils.buildErrorResponse(
                                HttpStatus.BAD_REQUEST,
                                messageId,
                                ex.getTechnicalMessage(),
                                List.of(ErrorDTO.builder()
                                        .code(ex.getTechnicalMessage().getCode())
                                        .message(ex.getTechnicalMessage().getMessage())
                                        .param(ex.getTechnicalMessage().getParam())
                                        .build())))
                .onErrorResume(TechnicalException.class, ex ->
                        handlerUtils.buildErrorResponse(
                                HttpStatus.INTERNAL_SERVER_ERROR,
                                messageId,
                                ex.getTechnicalMessage(),
                                List.of(ErrorDTO.builder()
                                        .code(ex.getTechnicalMessage().getCode())
                                        .message(ex.getTechnicalMessage().getMessage())
                                        .param(ex.getTechnicalMessage().getParam())
                                        .build())))
                .onErrorResume(ex ->
                        handlerUtils.buildErrorResponse(
                                HttpStatus.INTERNAL_SERVER_ERROR,
                                messageId,
                                TechnicalMessage.INTERNAL_ERROR,
                                List.of(ErrorDTO.builder()
                                        .code(TechnicalMessage.INTERNAL_ERROR.getCode())
                                        .message(TechnicalMessage.INTERNAL_ERROR.getMessage())
                                        .build())));
    }

    public Mono<ServerResponse> getBootcampsByIds(ServerRequest request) {
        String messageId = handlerUtils.getMessageId(request);
        String token = request.headers().firstHeader(HttpHeaders.AUTHORIZATION);

        return request.bodyToMono(IdsRequest.class)
                .flatMapMany(req ->
                        bootcampServicePort.findBootcampsByIds(req.ids())
                )
                .collectList()
                .flatMap(bootcamps ->
                        ServerResponse.ok()
                                .contentType(MediaType.APPLICATION_JSON)
                                .bodyValue(bootcamps)
                )
                .contextWrite(ctx -> {
                    if (messageId != null) ctx = ctx.put(X_MESSAGE_ID, messageId);
                    if (token != null) ctx = ctx.put(AUTH_TOKEN, token);
                    return ctx;
                })
                .onErrorResume(ex ->
                        handlerUtils.buildErrorResponse(
                                HttpStatus.INTERNAL_SERVER_ERROR,
                                messageId,
                                TechnicalMessage.INTERNAL_ERROR,
                                List.of()
                        ));
    }
}
