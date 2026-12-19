package com.hospital.appointment.dto.response;

import com.hospital.appointment.entity.AppointmentStatus;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;
import com.hospital.user.entity.Status;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Accessors(chain = true)
public class BookResponseDto {
    private Long numberOfWaiting;
    private AppointmentStatus status;

}

