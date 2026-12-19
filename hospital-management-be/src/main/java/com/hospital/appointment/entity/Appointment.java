package com.hospital.appointment.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.Accessors;

import java.time.LocalDateTime;
import com.hospital.common.entity.BaseEntity;
import com.hospital.patient.entity.Patient;
import com.hospital.doctor.entity.Doctor;
import com.hospital.timeslot.entity.TimeSlots;
import com.hospital.user.entity.Status;

@Entity
@Setter
@Getter
@Accessors(chain = true)
@AllArgsConstructor
@NoArgsConstructor
public class Appointment extends BaseEntity{

    private LocalDateTime timing;
    @Enumerated(EnumType.STRING)
    private AppointmentType appointmentType;

    @ManyToOne
    @JoinColumn(name = "patient_id", referencedColumnName = "id")
    private Patient patient;

    @ManyToOne
    @JoinColumn(name = "doctor_id", referencedColumnName = "id")
    private Doctor doctor;

    @ManyToOne
    @JoinColumn(name = "status_id", referencedColumnName = "id")
    private AppointmentStatus status;

    @ManyToOne
    @JoinColumn(name = "time_slots_id", referencedColumnName = "id")
    private TimeSlots timeSlots;

    @Override
    public String toString() {
        return "Appointment{" +
                "timing=" + timing +
                ", appointmentType=" + appointmentType +
                ", patient=" + patient +
                ", doctor=" + doctor +
                ", status=" + status +
                "} " + super.toString();
    }
}

