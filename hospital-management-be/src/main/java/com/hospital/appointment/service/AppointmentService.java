package com.hospital.appointment.service;

import com.hospital.appointment.dto.request.CreateAppointmentRequest;
import com.hospital.appointment.dto.request.SearchAppointmentRequest;
import com.hospital.appointment.dto.request.UpdateAppointmentRequest;
import com.hospital.appointment.dto.response.CreateAppointmentResponse;
import com.hospital.appointment.dto.response.GetAppointmentResponse;
import com.hospital.appointment.dto.response.SearchAppointmentResponse;
import com.hospital.appointment.dto.response.UpdateAppointmentResponse;
import com.hospital.appointment.repository.AppointmentRepository;
import com.hospital.appointment.specification.AppointmentSpecification;
import com.hospital.common.exception.ErrorCode;
import com.hospital.common.exception.HospitalBusinessException;
import com.hospital.common.security.JwtService;
import com.hospital.doctor.repository.DoctorRepository;
import com.hospital.appointment.dto.request.BookRequestDto;
import com.hospital.appointment.dto.response.BookResponseDto;
import com.hospital.common.dto.PageResponse;
import com.hospital.patient.entity.Patient;
import com.hospital.doctor.entity.Doctor;
import com.hospital.appointment.entity.Appointment;
import com.hospital.appointment.entity.AppointmentStatus;
import com.hospital.timeslot.entity.TimeSlots;
import com.hospital.timeslot.entity.TimeSlotsStatus;
import com.hospital.common.dto.PageResponse;
import com.hospital.appointment.dto.request.BookRequestDto;
import com.hospital.appointment.dto.response.BookResponseDto;
import com.hospital.medicalrecord.dto.response.GetMedicalRecordResponse;
import com.hospital.medicalrecord.service.*;
import com.hospital.patient.dto.response.GetPatientResponse;
import com.hospital.patient.repository.PatientRepository;
import com.hospital.status.repository.AppointmentStatusRepository;
import com.hospital.timeslot.repository.TimeSlotsRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class AppointmentService {
    private final AppointmentRepository appointmentRepository;
    private final PatientRepository patientRepository;
    private final DoctorRepository doctorRepository;
    private final MedicalRecordService medicalRecordService;
    private final AppointmentStatusRepository appointmentStatusRepository;
    private final TimeSlotsRepository timeSlotsRepository;
    private final JwtService jwtService;


    public PageResponse<GetAppointmentResponse> searchAppointment(SearchAppointmentRequest searchAppointmentRequest,
                                                                   int page, int size, String sortBy, String direction) {
            Sort sort = direction.equalsIgnoreCase("desc")
                ? Sort.by(sortBy).descending()
                : Sort.by(sortBy).ascending();
        Pageable pageable = PageRequest.of(page, size, sort);

        Specification<Appointment> specification  = Specification.where(null);
        specification = specification
                        .and(AppointmentSpecification.hasDoctorId(searchAppointmentRequest.getDoctorId()))
                        .and(AppointmentSpecification.hasPatientId(searchAppointmentRequest.getPatientId()))
                        .and(AppointmentSpecification.hasStatusId(searchAppointmentRequest.getStatusId()));

        Page<Appointment> appointmentPage = appointmentRepository.findAll(specification, pageable);

        List<Appointment> appointments = appointmentPage.getContent();

        List<GetAppointmentResponse> appointmentsResponse = new ArrayList<>();

        if (!appointments.isEmpty()) {
            for (Appointment appointment : appointments) {
                GetAppointmentResponse appointmentResponse = new GetAppointmentResponse();
                AppointmentStatus status = appointment.getStatus();

                appointmentResponse
                        .setId(appointment.getId())
                        .setTiming(appointment.getTiming())
                        .setAppointmentType(appointment.getAppointmentType())
                        .setDoctorId(appointment.getDoctor().getId())
                        .setPatientId(appointment.getPatient().getId())
                        .setCreatedBy(appointment.getCreatedBy())
                        .setCreatedAt(appointment.getCreatedAt())
                        .setUpdatedBy(appointment.getUpdatedBy())
                        .setUpdatedAt(appointment.getUpdatedAt())
                        .setStatusId(status != null ? status.getId() : null)
                        .setStatusName(status != null ? status.getNameEn() : null)
                        .setTimeSlotsId(appointment.getTimeSlots() != null
                                ? appointment.getTimeSlots().getId()
                                : null);

                appointmentsResponse.add(appointmentResponse);
            }
        }
        return PageResponse.<GetAppointmentResponse>builder()
                .data(appointmentsResponse)
                .page(appointmentPage.getNumber())
                .size(appointmentPage.getSize())
                .totalElements(appointmentPage.getTotalElements())
                .totalPages(appointmentPage.getTotalPages())
                .first(appointmentPage.isFirst())
                .last(appointmentPage.isLast())
                .build();

    }

    public GetAppointmentResponse getAppointmentById(Long id) {
        Optional<Appointment> appointment = appointmentRepository.findById(id);
        if (appointment.isEmpty()) {
            throw new HospitalBusinessException(HttpStatus.NOT_FOUND, ErrorCode.Appointment_NOT_FOUND.name(),
                    "Appointment with id ("+id+") not found");
        }
        Appointment appointmentDb = appointment.get();
        GetAppointmentResponse appointmentResponse = new GetAppointmentResponse();
        AppointmentStatus status = appointmentDb.getStatus();

        appointmentResponse
                .setId(appointmentDb.getId())
                .setTiming(appointmentDb.getTiming())
                .setAppointmentType(appointmentDb.getAppointmentType())
                .setDoctorId(appointmentDb.getDoctor().getId())
                .setPatientId(appointmentDb.getPatient().getId())
                .setCreatedBy(appointmentDb.getCreatedBy())
                .setCreatedAt(appointmentDb.getCreatedAt())
                .setUpdatedBy(appointmentDb.getUpdatedBy())
                .setUpdatedAt(appointmentDb.getUpdatedAt())
                .setStatusId(status != null ? status.getId() : null)
                .setStatusName(status != null ? status.getNameEn() : null)
                .setTimeSlotsId(appointmentDb.getTimeSlots() != null
                        ? appointmentDb.getTimeSlots().getId()
                        : null);
        return appointmentResponse;

    }

    public CreateAppointmentResponse createAppointment(CreateAppointmentRequest createAppointmentRequest) {
        Optional<Patient> patientOp = patientRepository.findById(createAppointmentRequest.getPatientId());
        Optional<Doctor> doctorOp = doctorRepository.findById(createAppointmentRequest.getDoctorId());
        Optional<AppointmentStatus> statusOp = appointmentStatusRepository.findById(createAppointmentRequest.getStatusId());

        if (patientOp.isEmpty()) {
            throw new HospitalBusinessException(HttpStatus.NOT_FOUND,ErrorCode.PATIENT_NOT_FOUND.name()
                    ,"patient with id ("+createAppointmentRequest.getPatientId()+") not found");        }
        if (doctorOp.isEmpty()) {
            throw new HospitalBusinessException(HttpStatus.NOT_FOUND,ErrorCode.DOCTOR_NOT_FOUND.name()
                    ,"doctor with id ("+createAppointmentRequest.getDoctorId()+") not found");
        }
        if (statusOp.isEmpty()) {
            throw new HospitalBusinessException(HttpStatus.CONFLICT, ErrorCode.INVALID_ID.name(), "invalid status id");
        }
        Appointment appointment = new Appointment();
        appointment.setTiming(createAppointmentRequest.getTiming());
        appointment.setAppointmentType(createAppointmentRequest.getAppointmentType());
        appointment.setPatient(patientOp.get());
        appointment.setDoctor(doctorOp.get());
        appointment.setStatus(statusOp.get());
        appointmentRepository.save(appointment);
        CreateAppointmentResponse appointmentResponse = new CreateAppointmentResponse();
        appointmentResponse.setId(appointment.getId());

        return appointmentResponse;

    }

    @Transactional
    public UpdateAppointmentResponse updateAppointment(UpdateAppointmentRequest updateAppointmentRequest) {

        Optional<Patient> patientOp = patientRepository.findById(updateAppointmentRequest.getPatientId());
        if (patientOp.isEmpty()) {
            throw new HospitalBusinessException(HttpStatus.NOT_FOUND, ErrorCode.PATIENT_NOT_FOUND.name(),
                    "patient with id (" + updateAppointmentRequest.getPatientId() + ") not found");
        }
        Optional<Doctor> doctorOp = doctorRepository.findById(updateAppointmentRequest.getDoctorId());
        if (doctorOp.isEmpty()) {
            throw new HospitalBusinessException(HttpStatus.NOT_FOUND, ErrorCode.DOCTOR_NOT_FOUND.name(),
                    "doctor with id (" + updateAppointmentRequest.getDoctorId() + ") not found");
        }
        Optional<AppointmentStatus> statusOp = appointmentStatusRepository.findById(updateAppointmentRequest.getStatusId());
        if (statusOp.isEmpty()) {
            throw new HospitalBusinessException(HttpStatus.CONFLICT, ErrorCode.INVALID_ID.name(), "invalid status id");
        }
        Optional<Appointment> appointmentTemp = appointmentRepository.findById(updateAppointmentRequest.getId());
        if (appointmentTemp.isEmpty()) {
            throw new HospitalBusinessException(HttpStatus.NOT_FOUND, ErrorCode.Appointment_NOT_FOUND.name(),
                    "Appointment with id (" + updateAppointmentRequest.getId() + ") not found");
        }

        Appointment appointment = appointmentTemp.get();
        TimeSlots currentSlot = appointment.getTimeSlots();
        TimeSlots requestedSlot = resolveSlotForUpdate(updateAppointmentRequest, currentSlot);

        if (currentSlot != null
                && !currentSlot.getId().equals(requestedSlot.getId())
                && currentSlot.getTimeSlotsStatus() == TimeSlotsStatus.BOOKED) {
            currentSlot.setTimeSlotsStatus(TimeSlotsStatus.AVAILABLE);
            timeSlotsRepository.save(currentSlot);
        }
        requestedSlot.setTimeSlotsStatus(TimeSlotsStatus.BOOKED);
        timeSlotsRepository.save(requestedSlot);

        appointment.setTiming(updateAppointmentRequest.getTiming());
        appointment.setAppointmentType(updateAppointmentRequest.getAppointmentType());
        appointment.setDoctor(doctorOp.get());
        appointment.setPatient(patientOp.get());
        appointment.setStatus(statusOp.get());
        appointment.setTimeSlots(requestedSlot);
        appointmentRepository.save(appointment);

        UpdateAppointmentResponse appointmentResponse = new UpdateAppointmentResponse();
        appointmentResponse.setId(appointment.getId());
        return appointmentResponse;
    }

    private TimeSlots resolveSlotForUpdate(UpdateAppointmentRequest request, TimeSlots currentSlot) {
        if (request.getTimeSlotsId() == null) {
            throw new HospitalBusinessException(HttpStatus.BAD_REQUEST, ErrorCode.TIME_SLOTS_NOT_FOUND.name(),
                    "time slot id is required");
        }
        Optional<TimeSlots> requestedSlotOp = timeSlotsRepository.findById(request.getTimeSlotsId());
        if (requestedSlotOp.isEmpty()) {
            throw new HospitalBusinessException(HttpStatus.NOT_FOUND, ErrorCode.TIME_SLOTS_NOT_FOUND.name(),
                    "time slot with id (" + request.getTimeSlotsId() + ") not found");
        }
        TimeSlots requestedSlot = requestedSlotOp.get();
        if (!requestedSlot.getDoctor().getId().equals(request.getDoctorId())) {
            throw new HospitalBusinessException(HttpStatus.CONFLICT, ErrorCode.INVALID_ID.name(),
                    "time slot with id (" + request.getTimeSlotsId() + ") does not belong to doctor ("
                            + request.getDoctorId() + ")");
        }
        boolean keepingCurrentSlot = currentSlot != null && currentSlot.getId().equals(requestedSlot.getId());
        if (!keepingCurrentSlot && requestedSlot.getTimeSlotsStatus() != TimeSlotsStatus.AVAILABLE) {
            throw new HospitalBusinessException(HttpStatus.CONFLICT, ErrorCode.INVALID_ID.name(),
                    "time slot with id (" + request.getTimeSlotsId() + ") is not available");
        }
        return requestedSlot;
    }

    public void deleteAppointment(Long id) {
        if (appointmentRepository.findById(id).isEmpty())
            throw new HospitalBusinessException(HttpStatus.NOT_FOUND, ErrorCode.Appointment_NOT_FOUND.name(),
                    "Appointment with id ("+id+") not found");        else
            appointmentRepository.deleteById(id);

    }

    @Transactional
    public BookResponseDto book(BookRequestDto bookRequestDto) {
        TimeSlots timeSlots = resolveAvailableTimeSlot(bookRequestDto);
        Optional<Patient> patientOp = patientRepository.findById(bookRequestDto.getPatientId());
        Optional<Doctor> doctorOp = doctorRepository.findById(bookRequestDto.getDoctorId());
        Optional<AppointmentStatus> appointmentStatusOp = appointmentStatusRepository.findById(1L);
        if (patientOp.isEmpty()) {
            throw new HospitalBusinessException(HttpStatus.NOT_FOUND,ErrorCode.PATIENT_NOT_FOUND.name()
                    ,"patient with id ("+bookRequestDto.getPatientId()+") not found");
        }
        if (doctorOp.isEmpty()) {
            throw new HospitalBusinessException(HttpStatus.NOT_FOUND,ErrorCode.DOCTOR_NOT_FOUND.name()
                    ,"doctor with id ("+bookRequestDto.getDoctorId()+") not found");
        }
        if (appointmentStatusOp.isEmpty()) {
            throw new HospitalBusinessException(HttpStatus.CONFLICT, ErrorCode.INVALID_ID.name(), "invalid status id");
        }
        Appointment appointment = new Appointment();
        appointment.setTiming(bookRequestDto.getAppointmentTiming())
                .setAppointmentType(bookRequestDto.getAppointmentType())
                .setPatient(patientOp.get())
                .setDoctor(doctorOp.get())
                .setTimeSlots(timeSlots)
                .setStatus(appointmentStatusOp.get());
        appointmentRepository.save(appointment);
        markTimeSlotBooked(timeSlots);

        List<Appointment> appointments = appointmentRepository.appointmentsStatusNewPaidPending();
        if (appointments.isEmpty())
            throw new HospitalBusinessException(HttpStatus.CONFLICT,ErrorCode.EMPTY_QUEUE.name(),"there is no appointments before you");

        BookResponseDto responseDto = new BookResponseDto();
        responseDto.setNumberOfWaiting(((long) appointments.size()) - 1) // number of (new + paid + pending)
                .setStatus(appointment.getStatus().getNameEn());

        return responseDto;

    }

    @Transactional
    public BookResponseDto bookWithPaid(BookRequestDto bookRequestDto) {
        TimeSlots timeSlots = resolveAvailableTimeSlot(bookRequestDto);

        Optional<Patient> patientOp = patientRepository.findById(bookRequestDto.getPatientId());
        if (patientOp.isEmpty()) {
            throw new HospitalBusinessException(HttpStatus.NOT_FOUND, ErrorCode.PATIENT_NOT_FOUND.name(),
                    "patient with id (" + bookRequestDto.getPatientId() + ") not found");
        }
        Optional<Doctor> doctorOp = doctorRepository.findById(bookRequestDto.getDoctorId());
        if (doctorOp.isEmpty()) {
            throw new HospitalBusinessException(HttpStatus.NOT_FOUND, ErrorCode.DOCTOR_NOT_FOUND.name(),
                    "doctor with id (" + bookRequestDto.getDoctorId() + ") not found");
        }
        Optional<AppointmentStatus> appointmentStatusOp = appointmentStatusRepository.findById(2L);
        if (appointmentStatusOp.isEmpty()) {
            throw new HospitalBusinessException(HttpStatus.CONFLICT, ErrorCode.INVALID_ID.name(), "invalid status id");
        }

        Appointment appointment = new Appointment();
        appointment.setTiming(bookRequestDto.getAppointmentTiming())
                .setAppointmentType(bookRequestDto.getAppointmentType())
                .setPatient(patientOp.get())
                .setDoctor(doctorOp.get())
                .setTimeSlots(timeSlots)
                .setStatus(appointmentStatusOp.get())
                .setCreatedAt(LocalDateTime.now())
                .setUpdatedAt(LocalDateTime.now());
        appointmentRepository.save(appointment);
        markTimeSlotBooked(timeSlots);

        List<Appointment> appointments = appointmentRepository.appointmentsStatusPaidPending();
        if (appointments.isEmpty())
            throw new HospitalBusinessException(HttpStatus.CONFLICT, ErrorCode.EMPTY_QUEUE.name(), "there is no appointments before you");
        BookResponseDto responseDto = new BookResponseDto();
        responseDto.setNumberOfWaiting(((long) appointments.size()) - 1) // number of (paid + pending)
                .setStatus(appointment.getStatus().getNameEn());

        return responseDto;
    }

    /**
     * A booking must reference a real, still-available slot that belongs to the selected doctor.
     */
    private TimeSlots resolveAvailableTimeSlot(BookRequestDto bookRequestDto) {
        if (bookRequestDto.getTimeSlotsId() == null) {
            throw new HospitalBusinessException(HttpStatus.BAD_REQUEST, ErrorCode.TIME_SLOTS_NOT_FOUND.name(),
                    "time slot id is required");
        }
        Optional<TimeSlots> timeSlotsOp = timeSlotsRepository.findById(bookRequestDto.getTimeSlotsId());
        if (timeSlotsOp.isEmpty()) {
            throw new HospitalBusinessException(HttpStatus.NOT_FOUND, ErrorCode.TIME_SLOTS_NOT_FOUND.name(),
                    "time slot with id (" + bookRequestDto.getTimeSlotsId() + ") not found");
        }
        TimeSlots timeSlots = timeSlotsOp.get();
        if (timeSlots.getTimeSlotsStatus() != TimeSlotsStatus.AVAILABLE) {
            throw new HospitalBusinessException(HttpStatus.CONFLICT, ErrorCode.INVALID_ID.name(),
                    "time slot with id (" + bookRequestDto.getTimeSlotsId() + ") is not available");
        }
        if (!timeSlots.getDoctor().getId().equals(bookRequestDto.getDoctorId())) {
            throw new HospitalBusinessException(HttpStatus.CONFLICT, ErrorCode.INVALID_ID.name(),
                    "time slot with id (" + bookRequestDto.getTimeSlotsId() + ") does not belong to doctor ("
                            + bookRequestDto.getDoctorId() + ")");
        }
        return timeSlots;
    }

    private void markTimeSlotBooked(TimeSlots timeSlots) {
        timeSlots.setTimeSlotsStatus(TimeSlotsStatus.BOOKED);
        timeSlotsRepository.save(timeSlots);
    }

    public BookResponseDto confirmBook(String phoneNumber) {

        Optional<Patient> patient = patientRepository.findByPhone(phoneNumber);
        if (patient.isEmpty()) {
            throw new HospitalBusinessException(HttpStatus.NOT_FOUND,ErrorCode.PATIENT_NOT_FOUND.name()
                    ,"patient with phone number ("+phoneNumber+") not found");        }

        Optional<Appointment> appointment1 = appointmentRepository.findFirstByPatientIdAndStatusIdOrderByCreatedAtAsc(patient.get().getId(), 1L);

        Optional<Appointment> appointment2 = appointmentRepository.findFirstByPatientIdAndStatusIdOrderByCreatedAtAsc(patient.get().getId(), 2L);

        if (appointment1.isEmpty() && appointment2.isEmpty()) {
            throw new HospitalBusinessException(HttpStatus.NOT_FOUND,ErrorCode.EMPTY_QUEUE.name(), "no appointments found");
        }
        Optional<AppointmentStatus> appointmentStatus = appointmentStatusRepository.findById(3L);
        if (appointmentStatus.isEmpty()) {
            throw new HospitalBusinessException(HttpStatus.BAD_REQUEST,ErrorCode.INVALID_ID.name(),"invalid status id");
        }

        if (appointment1.isPresent()) {
            Appointment appointmentDb1 = appointment1.get();
            appointmentDb1.setStatus(appointmentStatus.get());
            appointmentDb1.setUpdatedAt(LocalDateTime.now());
            appointmentRepository.save(appointmentDb1);

            BookResponseDto bookResponseDto = new BookResponseDto();
            bookResponseDto.setNumberOfWaiting(((long) appointmentRepository.appointmentsStatusPending().size()) - 1)              // number of (pending)
                    .setStatus(appointmentStatus.get().getNameEn());
            return bookResponseDto;
        }

        Appointment appointmentDb2 = appointment2.get();
        appointmentDb2.setStatus(appointmentStatus.get());
        appointmentDb2.setUpdatedAt(LocalDateTime.now());
        appointmentRepository.save(appointmentDb2);

        BookResponseDto bookResponseDto = new BookResponseDto();
        bookResponseDto.setNumberOfWaiting(((long) appointmentRepository.appointmentsStatusPending().size()) - 1)              // number of (pending)
                .setStatus(appointmentStatus.get().getNameEn());
        return bookResponseDto;
    }


    public GetPatientResponse currentPatient() {


        List<Appointment> appointments = appointmentRepository.appointmentsStatusPending();
        if (appointments.isEmpty()) {
            throw new HospitalBusinessException(HttpStatus.NOT_FOUND, ErrorCode.EMPTY_QUEUE.name(), "no appointments in pending");
        }
        Optional<Appointment> appointmentDb = appointments.stream().findFirst();
        Patient patientDb = appointmentDb.get().getPatient();
        List<GetMedicalRecordResponse> medicalRecordsResponse = medicalRecordService.getByPatientId(patientDb.getId());
        GetPatientResponse patientResponse = new GetPatientResponse();
        if (medicalRecordsResponse.isEmpty()) {
            patientResponse.setId(patientDb.getId())
                    .setName(patientDb.getName())
                    .setGender(patientDb.getGender())
                    .setPhone(patientDb.getPhone())
                    .setDateOfBirth(patientDb.getDateOfBirth())
                    .setMedicalRecords(new ArrayList<>())
                    .setCreatedAt(patientDb.getCreatedAt())
                    .setUpdatedAt(patientDb.getUpdatedAt());
        } else {
            patientResponse.setId(patientDb.getId())
                    .setName(patientDb.getName())
                    .setGender(patientDb.getGender())
                    .setPhone(patientDb.getPhone())
                    .setDateOfBirth(patientDb.getDateOfBirth())
                    .setMedicalRecords(medicalRecordsResponse)
                    .setCreatedAt(patientDb.getCreatedAt())
                    .setUpdatedAt(patientDb.getUpdatedAt());
        }
        return patientResponse;
    }


    @Transactional
    public GetPatientResponse next() {
        List<Appointment> appointments = appointmentRepository.appointmentsStatusPending();
        GetPatientResponse patientResponse = currentPatient();
        if (appointments.isEmpty()) {
            throw new HospitalBusinessException(HttpStatus.NOT_FOUND, ErrorCode.EMPTY_QUEUE.name(), "no appointments in pending");
        }
        Optional<Appointment> currentAppointment = appointments.stream().findFirst();
        AppointmentStatus finishedStatus = appointmentStatusRepository.findById(5L)
                .orElseThrow(() -> new HospitalBusinessException(HttpStatus.CONFLICT, ErrorCode.INVALID_ID.name(),
                        "invalid status id"));
        Appointment currentAppointmentDb = currentAppointment.get();
        currentAppointmentDb.setStatus(finishedStatus);
        currentAppointmentDb.setUpdatedAt(LocalDateTime.now());
        appointmentRepository.save(currentAppointmentDb);

        return patientResponse;
    }
}
