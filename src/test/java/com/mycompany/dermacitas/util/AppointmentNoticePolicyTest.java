package com.mycompany.dermacitas.util;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.time.LocalDateTime;
import org.junit.jupiter.api.Test;

class AppointmentNoticePolicyTest {
    @Test
    void allowsActionAtTheMinimumBoundaryAndRejectsAnEarlierAction() {
        LocalDateTime now = LocalDateTime.of(2026, 11, 29, 10, 0);

        assertDoesNotThrow(() -> AppointmentNoticePolicy.requireMinimumNotice(
                now.plusHours(24).toLocalDate(),
                now.plusHours(24).toLocalTime(), 24, now));
        assertThrows(IllegalArgumentException.class,
                () -> AppointmentNoticePolicy.requireMinimumNotice(
                        now.plusHours(23).toLocalDate(),
                        now.plusHours(23).toLocalTime(), 24, now));
        assertDoesNotThrow(() -> AppointmentNoticePolicy.requireMinimumNotice(
                now.plusHours(6).toLocalDate(),
                now.plusHours(6).toLocalTime(), 6, now));
        assertThrows(IllegalArgumentException.class,
                () -> AppointmentNoticePolicy.requireMinimumNotice(
                        now.plusHours(5).toLocalDate(),
                        now.plusHours(5).toLocalTime(), 6, now));
    }

    @Test
    void noNoticePeriodAllowsImmediateAdministrativeAction() {
        LocalDateTime now = LocalDateTime.of(2026, 11, 29, 10, 0);

        assertDoesNotThrow(() -> AppointmentNoticePolicy.requireMinimumNotice(
                now.toLocalDate(), now.toLocalTime(), 0, now));
    }
}
