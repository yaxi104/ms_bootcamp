package com.reactivo.bootcamp.infrastructure.entrypoints.mapper;

import com.reactivo.bootcamp.domain.model.BootcampIdCapacities;
import com.reactivo.bootcamp.infrastructure.entrypoints.dto.request.BootcampDTO;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
public interface BootcampMapper {

    BootcampIdCapacities toDomain(BootcampDTO bootcampDTO);
}
