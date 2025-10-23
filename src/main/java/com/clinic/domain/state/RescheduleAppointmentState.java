package com.clinic.domain.state;
import java.time.LocalDateTime;
public record RescheduleAppointmentState (String appointmentId, LocalDateTime newDateTime, LocalDateTime oldDateTime, String newDoctorId, String oldDoctorId) {
}
