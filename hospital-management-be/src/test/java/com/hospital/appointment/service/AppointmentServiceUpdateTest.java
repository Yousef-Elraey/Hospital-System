package com.hospital.appointment.service;

import com.hospital.appointment.dto.request.UpdateAppointmentRequest;
import com.hospital.appointment.dto.response.UpdateAppointmentResponse;
import com.hospital.appointment.entity.Appointment;
import com.hospital.appointment.entity.AppointmentStatus;
import com.hospital.appointment.entity.AppointmentType;
import com.hospital.appointment.repository.AppointmentRepository;
import com.hospital.common.exception.HospitalBusinessException;
import com.hospital.common.security.JwtService;
import com.hospital.doctor.entity.Doctor;
import com.hospital.doctor.repository.DoctorRepository;
import com.hospital.medicalrecord.service.MedicalRecordService;
import com.hospital.patient.entity.Patient;
import com.hospital.patient.repository.PatientRepository;
import com.hospital.status.repository.AppointmentStatusRepository;
import com.hospital.timeslot.entity.TimeSlots;
import com.hospital.timeslot.entity.TimeSlotsStatus;
import com.hospital.timeslot.repository.TimeSlotsRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AppointmentServiceUpdateTest {

    @Mock
    private AppointmentRepository appointmentRepository;
    @Mock
    private PatientRepository patientRepository;
    @Mock
    private DoctorRepository doctorRepository;
    @Mock
    private MedicalRecordService medicalRecordService;
    @Mock
    private AppointmentStatusRepository appointmentStatusRepository;
    @Mock
    private TimeSlotsRepository timeSlotsRepository;
    @Mock
    private JwtService jwtService;

    @InjectMocks
    private AppointmentService appointmentService;

    private Doctor doctor;
    private Patient patient;
    private AppointmentStatus status;
    private Appointment appointment;
    private TimeSlots currentSlot;
    private TimeSlots newSlot;

    @BeforeEach
    void setUp() {
        doctor = new Doctor();
        doctor.setId(1L);
        patient = new Patient();
        patient.setId(2L);
        status = new AppointmentStatus().setId(1L).setNameEn("new");

        currentSlot = new TimeSlots()
                .setId(3L)
                .setDoctor(doctor)
                .setDay(LocalDate.of(2026, 12, 21))
                .setStart(LocalTime.of(9, 0))
                .setEnd(LocalTime.of(9, 30))
                .setAppointmentType(AppointmentType.INITIAL_CONSULTATION)
                .setTimeSlotsStatus(TimeSlotsStatus.BOOKED);
        newSlot = new TimeSlots()
                .setId(4L)
                .setDoctor(doctor)
                .setDay(LocalDate.of(2026, 12, 21))
                .setStart(LocalTime.of(10, 0))
                .setEnd(LocalTime.of(10, 30))
                .setAppointmentType(AppointmentType.FOLLOW_UP_CONSULTATION)
                .setTimeSlotsStatus(TimeSlotsStatus.AVAILABLE);

        appointment = new Appointment()
                .setDoctor(doctor)
                .setPatient(patient)
                .setStatus(status)
                .setTimeSlots(currentSlot)
                .setTiming(LocalDateTime.of(2026, 12, 21, 9, 0))
                .setAppointmentType(AppointmentType.INITIAL_CONSULTATION);
        appointment.setId(10L);
    }

    private UpdateAppointmentRequest request(Long timeSlotsId) {
        return new UpdateAppointmentRequest()
                .setId(10L)
                .setTiming(LocalDateTime.of(2026, 12, 21, 10, 0))
                .setAppointmentType(AppointmentType.FOLLOW_UP_CONSULTATION)
                .setDoctorId(1L)
                .setPatientId(2L)
                .setStatusId(1L)
                .setTimeSlotsId(timeSlotsId);
    }

    private void stubBaseLookups() {
        when(patientRepository.findById(2L)).thenReturn(Optional.of(patient));
        when(doctorRepository.findById(1L)).thenReturn(Optional.of(doctor));
        when(appointmentStatusRepository.findById(1L)).thenReturn(Optional.of(status));
        when(appointmentRepository.findById(10L)).thenReturn(Optional.of(appointment));
    }

    @Test
    void updateToANewAvailableSlotReleasesTheOldSlotAndBooksTheNewOne() {
        stubBaseLookups();
        when(timeSlotsRepository.findById(4L)).thenReturn(Optional.of(newSlot));

        UpdateAppointmentResponse response = appointmentService.updateAppointment(request(4L));

        assertThat(response.getId()).isEqualTo(10L);
        assertThat(currentSlot.getTimeSlotsStatus()).isEqualTo(TimeSlotsStatus.AVAILABLE);
        assertThat(newSlot.getTimeSlotsStatus()).isEqualTo(TimeSlotsStatus.BOOKED);
        assertThat(appointment.getTimeSlots()).isSameAs(newSlot);
        assertThat(appointment.getTiming()).isEqualTo(LocalDateTime.of(2026, 12, 21, 10, 0));
        assertThat(appointment.getAppointmentType()).isEqualTo(AppointmentType.FOLLOW_UP_CONSULTATION);
        verify(timeSlotsRepository).save(currentSlot);
        verify(timeSlotsRepository).save(newSlot);
        verify(appointmentRepository).save(appointment);
    }

    @Test
    void updateThatKeepsTheCurrentBookedSlotIsAllowed() {
        stubBaseLookups();
        when(timeSlotsRepository.findById(3L)).thenReturn(Optional.of(currentSlot));

        appointmentService.updateAppointment(request(3L));

        assertThat(currentSlot.getTimeSlotsStatus()).isEqualTo(TimeSlotsStatus.BOOKED);
        assertThat(appointment.getTimeSlots()).isSameAs(currentSlot);
        verify(timeSlotsRepository).save(currentSlot);
        verify(appointmentRepository).save(appointment);
    }

    @Test
    void updateRejectsANewSlotThatIsNotAvailable() {
        stubBaseLookups();
        newSlot.setTimeSlotsStatus(TimeSlotsStatus.BOOKED);
        when(timeSlotsRepository.findById(4L)).thenReturn(Optional.of(newSlot));

        assertThatThrownBy(() -> appointmentService.updateAppointment(request(4L)))
                .isInstanceOf(HospitalBusinessException.class)
                .satisfies(ex -> assertThat(((HospitalBusinessException) ex).getStatus())
                        .isEqualTo(HttpStatus.CONFLICT));

        verify(timeSlotsRepository, never()).save(any());
        verify(appointmentRepository, never()).save(any());
        assertThat(currentSlot.getTimeSlotsStatus()).isEqualTo(TimeSlotsStatus.BOOKED);
    }

    @Test
    void updateRejectsASlotBelongingToAnotherDoctor() {
        stubBaseLookups();
        Doctor otherDoctor = new Doctor();
        otherDoctor.setId(99L);
        newSlot.setDoctor(otherDoctor);
        when(timeSlotsRepository.findById(4L)).thenReturn(Optional.of(newSlot));

        assertThatThrownBy(() -> appointmentService.updateAppointment(request(4L)))
                .isInstanceOf(HospitalBusinessException.class)
                .satisfies(ex -> assertThat(((HospitalBusinessException) ex).getStatus())
                        .isEqualTo(HttpStatus.CONFLICT));

        verify(timeSlotsRepository, never()).save(any());
        verify(appointmentRepository, never()).save(any());
    }
}
