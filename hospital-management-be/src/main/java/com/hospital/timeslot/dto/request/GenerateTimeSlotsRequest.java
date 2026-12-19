package com.hospital.timeslot.dto.request;

import com.hospital.appointment.entity.AppointmentType;
import com.hospital.timeslot.entity.TimeSlotsStatus;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.Accessors;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

@Setter
@Getter
@Accessors(chain = true)
@AllArgsConstructor
@NoArgsConstructor
public class GenerateTimeSlotsRequest {
    @Schema(
            type = "string",
            format = "time",
            example = "09:00"
    )
    private LocalTime start;
    @Schema(
            type = "string",
            format = "time",
            example = "09:00"
    )
    private LocalTime end;
    private LocalDate dayStart;
    private LocalDate dayEnd;
    private Long doctorId;
    private Long duration;
    private List<String> days;
    private AppointmentType appointmentType;
    private TimeSlotsStatus timeSlotsStatus;

}
