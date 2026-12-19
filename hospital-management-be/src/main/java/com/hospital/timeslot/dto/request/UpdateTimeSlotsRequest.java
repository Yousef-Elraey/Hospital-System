package com.hospital.timeslot.dto.request;

import com.hospital.appointment.entity.AppointmentType;
import com.hospital.timeslot.entity.TimeSlotsStatus;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.Accessors;

import java.time.LocalDate;
import java.time.LocalTime;

@Setter
@Getter
@AllArgsConstructor
@NoArgsConstructor
@Accessors(chain = true)
public class UpdateTimeSlotsRequest {
    private Long id;

    @NotNull(message = "doctor_id is required")
    private Long doctorId;

    @NotNull(message = "day is required")
    private LocalDate day;

    @NotNull(message = "time is required")
    private LocalTime start;

    @NotNull(message = "time is required")
    private LocalTime end;
    @NotNull(message = "status is required")
    private TimeSlotsStatus timeSlotsStatus;

    @NotNull(message = "appointment type is required")
    private AppointmentType appointmentType;

}

