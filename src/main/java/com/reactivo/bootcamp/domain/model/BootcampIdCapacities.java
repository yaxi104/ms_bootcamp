package com.reactivo.bootcamp.domain.model;

import java.time.LocalDateTime;
import java.util.List;

public record BootcampIdCapacities(String name, String description, LocalDateTime releaseDate, Integer duration,
                                   List<Long> idCapacities) {
}