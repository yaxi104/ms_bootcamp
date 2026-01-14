package com.reactivo.bootcamp.infrastructure.adapters.persistence.bootcamp.mapper;

import com.reactivo.bootcamp.domain.model.Bootcamp;
import com.reactivo.bootcamp.infrastructure.adapters.persistence.bootcamp.entity.BootcampEntity;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
public interface BootcampEntityMapper {
    Bootcamp toModel(BootcampEntity entity);

    BootcampEntity toEntity(Bootcamp bootcamp);
}
