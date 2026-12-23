package com.hospital.appointment.service;

import com.hospital.appointment.dto.request.BookRequestDto;
import com.hospital.appointment.dto.response.BookResponseDto;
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
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AppointmentServiceBookTest {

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
    private TimeSlots slot;

    @BeforeEach
    void setUp() {
        doctor = new Doctor();
        doctor.setId(1L);
        patient = new Patient();
        patient.setId(2L);
        slot = new TimeSlots()
                .setId(3L)
                .setDoctor(doctor)
                .setDay(LocalDate.of(2026, 12, 20))
                .setStart(LocalTime.of(9, 0))
                .setEnd(LocalTime.of(9, 30))
                .setAppointmentType(AppointmentType.INITIAL_CONSULTATION)
                .setTimeSlotsStatus(TimeSlotsStatus.AVAILABLE);
    }

    private BookRequestDto request() {
        return new BookRequestDto()
                .setTimeSlotsId(3L)
                .setPatientId(2L)
                .setDoctorId(1L)
                .setAppointmentTiming(LocalDateTime.of(2026, 12, 20, 9, 0))
                .setAppointmentType(AppointmentType.INITIAL_CONSULTATION);
    }

    private void stubLookups() {
        when(timeSlotsRepository.findById(3L)).thenReturn(Optional.of(slot));
        when(patientRepository.findById(2L)).thenReturn(Optional.of(patient));
        when(doctorRepository.findById(1L)).thenReturn(Optional.of(doctor));
    }

    @Test
    void bookMarksTheChosenSlotAsBookedAndLinksItToTheAppointment() {
        stubLookups();
        AppointmentStatus newStatus = new AppointmentStatus().setId(1L).setNameEn("new");
        when(appointmentStatusRepository.findById(1L)).thenReturn(Optional.of(newStatus));
        when(appointmentRepository.save(any(Appointment.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(appointmentRepository.appointmentsStatusNewPaidPending()).thenReturn(List.of(new Appointment()));

        BookResponseDto response = appointmentService.book(request());

        ArgumentCaptor<Appointment> captor = ArgumentCaptor.forClass(Appointment.class);
        verify(appointmentRepository).save(captor.capture());
        assertThat(captor.getValue().getTimeSlots()).isSameAs(slot);
        assertThat(captor.getValue().getStatus()).isSameAs(newStatus);
        assertThat(slot.getTimeSlotsStatus()).isEqualTo(TimeSlotsStatus.BOOKED);
        verify(timeSlotsRepository).save(slot);
        assertThat(response.getStatus()).isEqualTo("new");
        assertThat(response.getNumberOfWaiting()).isZero();
    }

    @Test
    void bookRejectsATimeSlotThatIsNoLongerAvailable() {
        slot.setTimeSlotsStatus(TimeSlotsStatus.BOOKED);
        when(timeSlotsRepository.findById(3L)).thenReturn(Optional.of(slot));

        assertThatThrownBy(() -> appointmentService.book(request()))
                .isInstanceOf(HospitalBusinessException.class)
                .satisfies(ex -> assertThat(((HospitalBusinessException) ex).getStatus())
                        .isEqualTo(HttpStatus.CONFLICT));

        verify(appointmentRepository, never()).save(any());
        verify(timeSlotsRepository, never()).save(any());
    }

    @Test
    void bookRejectsATimeSlotThatBelongsToAnotherDoctor() {
        Doctor otherDoctor = new Doctor();
        otherDoctor.setId(99L);
        slot.setDoctor(otherDoctor);
        when(timeSlotsRepository.findById(3L)).thenReturn(Optional.of(slot));

        assertThatThrownBy(() -> appointmentService.book(request()))
                .isInstanceOf(HospitalBusinessException.class);

        verify(appointmentRepository, never()).save(any());
    }

    @Test
    void bookWithPaidAlsoLinksAndBooksTheSlot() {
        stubLookups();
        AppointmentStatus paidStatus = new AppointmentStatus().setId(2L).setNameEn("paid");
        when(appointmentStatusRepository.findById(2L)).thenReturn(Optional.of(paidStatus));
        when(appointmentRepository.save(any(Appointment.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(appointmentRepository.appointmentsStatusPaidPending()).thenReturn(List.of(new Appointment()));

        BookResponseDto response = appointmentService.bookWithPaid(request());

        ArgumentCaptor<Appointment> captor = ArgumentCaptor.forClass(Appointment.class);
        verify(appointmentRepository).save(captor.capture());
        assertThat(captor.getValue().getTimeSlots()).isSameAs(slot);
        assertThat(captor.getValue().getStatus()).isSameAs(paidStatus);
        assertThat(slot.getTimeSlotsStatus()).isEqualTo(TimeSlotsStatus.BOOKED);
        verify(timeSlotsRepository).save(slot);
        assertThat(response.getStatus()).isEqualTo("paid");
    }
}
