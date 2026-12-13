package com.foodshare.common;

import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;

@Component
public class TimeProvider {
    public static final ZoneId IST_ZONE = ZoneId.of("Asia/Kolkata");
    private final Clock clock;

    public TimeProvider() {
        this.clock = Clock.system(IST_ZONE);
    }

    public TimeProvider(Clock clock) {
        this.clock = clock.withZone(IST_ZONE);
    }

    public LocalDate today() {
        return LocalDate.now(clock);
    }

    public LocalTime nowTime() {
        return LocalTime.now(clock);
    }

    public LocalDateTime nowDateTime() {
        return LocalDateTime.now(clock);
    }

    public Instant nowInstant() {
        return Instant.now(clock);
    }
}
