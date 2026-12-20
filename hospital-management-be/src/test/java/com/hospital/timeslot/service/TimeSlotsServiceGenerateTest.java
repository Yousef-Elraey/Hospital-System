package com.hospital.timeslot.service;

import com.hospital.appointment.entity.AppointmentType;
import com.hospital.common.exception.HospitalBusinessException;
import com.hospital.doctor.entity.Doctor;
import com.hospital.doctor.repository.DoctorRepository;
import com.hospital.timeslot.dto.request.GenerateTimeSlotsRequest;
import com.hospital.timeslot.dto.response.GenerateTimeSlotsResponse;
import com.hospital.timeslot.entity.TimeSlots;
import com.hospital.timeslot.entity.TimeSlotsStatus;
import com.hospital.timeslot.repository.TimeSlotsRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TimeSlotsServiceGenerateTest {

    @Mock
    private TimeSlotsRepository timeSlotsRepository;
    @Mock
    private DoctorRepository doctorRepository;

    @InjectMocks
    private TimeSlotsService timeSlotsService;

    @Test
    void generateTimeSlotsSavesMatchingDaysAndReturnsTheCreatedCount() {
        Doctor doctor = new Doctor();
        doctor.setId(1L);
        when(doctorRepository.findById(1L)).thenReturn(Optional.of(doctor));

        GenerateTimeSlotsRequest request = new GenerateTimeSlotsRequest()
                .setDoctorId(1L)
                .setDayStart(LocalDate.of(2026, 12, 21)) // Monday
                .setDayEnd(LocalDate.of(2026, 12, 22))   // Tuesday
                .setStart(LocalTime.of(9, 0))
                .setEnd(LocalTime.of(10, 30))
                .setDuration(30L)
                .setDays(List.of("monday"))
                .setAppointmentType(AppointmentType.INITIAL_CONSULTATION);

        GenerateTimeSlotsResponse response = timeSlotsService.generateTimeSlots(request);

        assertThat(response.getCreatedCount()).isEqualTo(3L);
        assertThat(response.getMessage()).isEqualTo("time slots generated");

        ArgumentCaptor<TimeSlots> captor = ArgumentCaptor.forClass(TimeSlots.class);
        verify(timeSlotsRepository, times(3)).save(captor.capture());
        List<TimeSlots> saved = captor.getAllValues();
        assertThat(saved).extracting(TimeSlots::getStart).containsExactly(
                LocalTime.of(9, 0), LocalTime.of(9, 30), LocalTime.of(10, 0));
        assertThat(saved).extracting(TimeSlots::getEnd).containsExactly(
                LocalTime.of(9, 30), LocalTime.of(10, 0), LocalTime.of(10, 30));
        assertThat(saved).allSatisfy(slot -> {
            assertThat(slot.getDoctor()).isSameAs(doctor);
            assertThat(slot.getDay()).isEqualTo(LocalDate.of(2026, 12, 21));
            assertThat(slot.getTimeSlotsStatus()).isEqualTo(TimeSlotsStatus.AVAILABLE);
            assertThat(slot.getAppointmentType()).isEqualTo(AppointmentType.INITIAL_CONSULTATION);
        });
    }

    @Test
    void generateTimeSlotsRejectsUnknownDoctor() {
        when(doctorRepository.findById(99L)).thenReturn(Optional.empty());
        GenerateTimeSlotsRequest request = new GenerateTimeSlotsRequest()
                .setDoctorId(99L)
                .setDayStart(LocalDate.of(2026, 12, 21))
                .setDayEnd(LocalDate.of(2026, 12, 22))
                .setStart(LocalTime.of(9, 0))
                .setEnd(LocalTime.of(10, 0))
                .setDuration(30L)
                .setDays(List.of("MONDAY"))
                .setAppointmentType(AppointmentType.INITIAL_CONSULTATION);

        assertThatThrownBy(() -> timeSlotsService.generateTimeSlots(request))
                .isInstanceOf(HospitalBusinessException.class);
        verify(timeSlotsRepository, never()).save(any());
    }
}
