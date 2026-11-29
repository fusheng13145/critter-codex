package com.just.critter.volunteer.service;

import java.time.LocalDate;

public record ScheduleView(
        LocalDate weekStart,
        String slot,
        String note) {
}
