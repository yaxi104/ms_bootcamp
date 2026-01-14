package com.reactivo.bootcamp.infrastructure.entrypoints.dto.request;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;

@Data
@Builder(toBuilder = true)
@AllArgsConstructor
@NoArgsConstructor
public class BootcampDTO {
    private String name;
    private String description;
    private LocalDateTime releaseDate;
    private Integer duration;
    private List<Long> idCapacities;
}
