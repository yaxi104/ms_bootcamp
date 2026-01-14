package com.reactivo.bootcamp.domain.utils;

import com.reactivo.bootcamp.domain.model.BootcampIdCapacities;
import reactor.core.publisher.Mono;

import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;

import static com.reactivo.bootcamp.domain.constants.Constants.MAX_CAPACITY;
import static com.reactivo.bootcamp.domain.constants.Constants.MIN_CAPACITY;

public final class ValidationHelper {

    private ValidationHelper() {
    }

    public static Mono<BootcampIdCapacities> validateBootcamp(BootcampIdCapacities bootcamp) {
        return Mono.just(bootcamp)
                .map(ValidationHelper::sanitizeBootcamp)
                .filter(ValidationHelper::hasRequiredFields)
                .filter(ValidationHelper::hasValidCapacities);
    }

    private static BootcampIdCapacities sanitizeBootcamp(BootcampIdCapacities bootcamp) {
        String name = validString(bootcamp.name());
        String description = validString(bootcamp.description());
        LocalDateTime releaseDate = validReleaseDate(bootcamp.releaseDate());
        Integer duration = validDuration(bootcamp.duration());
        List<Long> uniqueIds = bootcamp.idCapacities() != null
                ? bootcamp.idCapacities().stream().distinct().toList()
                : Collections.emptyList();
        return new BootcampIdCapacities(name, description, releaseDate, duration, uniqueIds);
    }

    private static String validString(String str) {
        return (str != null && !str.isBlank()) ? str : null;
    }

    private static LocalDateTime validReleaseDate(LocalDateTime date) {
        return (date != null && date.isAfter(LocalDateTime.now())) ? date : null;
    }

    private static Integer validDuration(Integer duration) {
        return (duration != null && duration > 0) ? duration : null;
    }

    private static boolean hasRequiredFields(BootcampIdCapacities bootcamp) {
        return bootcamp.name() != null && bootcamp.description() != null
                && bootcamp.releaseDate() != null
                && bootcamp.duration() != null;
    }

    private static boolean hasValidCapacities(BootcampIdCapacities bootcamp) {
        return bootcamp.idCapacities().size() >= MIN_CAPACITY
                && bootcamp.idCapacities().size() <= MAX_CAPACITY;
    }
}

