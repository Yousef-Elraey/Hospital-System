package com.hospital.timeslot.dto.response;

import com.hospital.appointment.entity.AppointmentType;
import com.hospital.timeslot.entity.TimeSlotsStatus;
import lombok.Getter;
import lombok.Setter;
import lombok.experimental.Accessors;

import java.time.LocalDate;
import java.time.LocalTime;

@Setter
@Getter
@Accessors(chain = true)
public class SearchTimeSlotsResponse {
    private Long id;
    private String doctorName;
    private LocalDate day;
    private LocalTime start;
    private LocalTime end;
    private TimeSlotsStatus timeSlotsStatus;
    private AppointmentType appointmentType;
}
