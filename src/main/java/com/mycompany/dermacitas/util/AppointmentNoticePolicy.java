package com.mycompany.dermacitas.util;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

/** Patient appointment change notice periods. */
public final class AppointmentNoticePolicy {
    public static final int CANCELLATION_HOURS = 24;
    public static final int RESCHEDULING_HOURS = 6;

    private AppointmentNoticePolicy() {
    }

    /** Rejects a patient action made inside the configured notice period. */
    public static void requireMinimumNotice(LocalDate appointmentDate,
                                            LocalTime appointmentTime,
                                            int minimumHours,
                                            LocalDateTime now) {
        if (minimumHours <= 0) {
            return;
        }
        LocalDateTime appointment = appointmentDate.atTime(appointmentTime);
        if (appointment.isBefore(now.plusHours(minimumHours))) {
            throw new IllegalArgumentException(
                    "La operación requiere al menos " + minimumHours
                    + " horas de antelación");
        }
    }
}
