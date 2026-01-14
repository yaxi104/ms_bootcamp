package com.reactivo.bootcamp.domain.model;

import java.time.LocalDateTime;
import java.util.List;

public record BootcampWithCapacities(Long id, String name, String description, LocalDateTime releaseDate,
                                     Integer duration, List<CapacityWithTechnologies> capacities) {
}
