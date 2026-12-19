package com.hospital.report.service;

import com.hospital.billing.entity.Billing;
import com.hospital.patient.entity.Gender;
import com.hospital.patient.entity.Patient;
import com.hospital.report.dto.response.ReportSummaryResponse;
import com.hospital.report.repository.ReportRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ReportServiceTest {

    private static final DateTimeFormatter MONTH_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM");

    @Mock
    private ReportRepository reportRepository;

    private ReportService reportService;

    @BeforeEach
    void setUp() {
        reportService = new ReportService(reportRepository);
    }

    @Test
    void buildsKpisWithTrendsFromRepositoryCounts() {
        when(reportRepository.countPatients()).thenReturn(120L);
        when(reportRepository.countDoctors()).thenReturn(8L);
        when(reportRepository.countAppointments()).thenReturn(340L);
        when(reportRepository.sumBillingBetween(any(), any())).thenReturn(2500L, 2000L);
        when(reportRepository.countPatientsCreatedBetween(any(), any())).thenReturn(15L, 10L);
        when(reportRepository.countDoctorsCreatedBetween(any(), any())).thenReturn(0L, 0L);
        when(reportRepository.countAppointmentsCreatedBetween(any(), any())).thenReturn(30L, 40L);
        stubEmptyBreakdowns();

        ReportSummaryResponse summary = reportService.getSummary();

        assertThat(summary.getKpis().getTotalPatients()).isEqualTo(120L);
        assertThat(summary.getKpis().getTotalDoctors()).isEqualTo(8L);
        assertThat(summary.getKpis().getTotalAppointments()).isEqualTo(340L);
        assertThat(summary.getKpis().getMonthlyRevenue()).isEqualTo(2500L);
        assertThat(summary.getKpis().getPatientTrend()).isEqualTo(50.0);
        assertThat(summary.getKpis().getDoctorTrend()).isEqualTo(0.0);
        assertThat(summary.getKpis().getAppointmentTrend()).isEqualTo(-25.0);
        assertThat(summary.getKpis().getRevenueTrend()).isEqualTo(25.0);
    }

    @Test
    void fillsEveryMonthInRegistrationAndRevenueSeries() {
        when(reportRepository.countPatients()).thenReturn(0L);
        when(reportRepository.countDoctors()).thenReturn(0L);
        when(reportRepository.countAppointments()).thenReturn(0L);
        when(reportRepository.sumBillingBetween(any(), any())).thenReturn(0L);
        when(reportRepository.countPatientsCreatedBetween(any(), any())).thenReturn(0L);
        when(reportRepository.countDoctorsCreatedBetween(any(), any())).thenReturn(0L);
        when(reportRepository.countAppointmentsCreatedBetween(any(), any())).thenReturn(0L);

        String currentMonth = YearMonth.now().format(MONTH_FORMAT);
        when(reportRepository.patientRegistrationsSince(any()))
                .thenReturn(List.<Object[]>of(new Object[]{currentMonth, 7L}));
        when(reportRepository.monthlyRevenueSince(any()))
                .thenReturn(List.<Object[]>of(new Object[]{currentMonth, 900L}));
        when(reportRepository.patientsByGender()).thenReturn(List.of());
        when(reportRepository.doctorsBySpeciality()).thenReturn(List.of());
        when(reportRepository.topDoctorsByAppointments(anyInt())).thenReturn(List.of());
        when(reportRepository.appointmentsByStatus()).thenReturn(List.of());
        when(reportRepository.recentBillings(anyInt())).thenReturn(List.of());

        ReportSummaryResponse summary = reportService.getSummary();

        assertThat(summary.getPatientRegistrations()).hasSize(12);
        assertThat(summary.getPatientRegistrations().get(11).getMonthKey()).isEqualTo(currentMonth);
        assertThat(summary.getPatientRegistrations().get(11).getCount()).isEqualTo(7L);
        assertThat(summary.getPatientRegistrations().get(10).getCount()).isZero();

        assertThat(summary.getMonthlyRevenue()).hasSize(6);
        assertThat(summary.getMonthlyRevenue().get(5).getMonthKey()).isEqualTo(currentMonth);
        assertThat(summary.getMonthlyRevenue().get(5).getRevenue()).isEqualTo(900L);
    }

    @Test
    void mapsCategoryBreakdownsAndRecentTransactions() {
        when(reportRepository.countPatients()).thenReturn(2L);
        when(reportRepository.countDoctors()).thenReturn(1L);
        when(reportRepository.countAppointments()).thenReturn(1L);
        when(reportRepository.sumBillingBetween(any(), any())).thenReturn(0L);
        when(reportRepository.countPatientsCreatedBetween(any(), any())).thenReturn(0L);
        when(reportRepository.countDoctorsCreatedBetween(any(), any())).thenReturn(0L);
        when(reportRepository.countAppointmentsCreatedBetween(any(), any())).thenReturn(0L);
        when(reportRepository.patientRegistrationsSince(any())).thenReturn(List.of());
        when(reportRepository.monthlyRevenueSince(any())).thenReturn(List.of());

        when(reportRepository.patientsByGender()).thenReturn(List.<Object[]>of(
                new Object[]{Gender.FEMALE, 2L}));
        when(reportRepository.doctorsBySpeciality()).thenReturn(List.<Object[]>of(
                new Object[]{"Cardiology", "أمراض القلب", 1L}));
        when(reportRepository.topDoctorsByAppointments(anyInt())).thenReturn(List.<Object[]>of(
                new Object[]{"Dr. Sara", 5L}));
        when(reportRepository.appointmentsByStatus()).thenReturn(List.<Object[]>of(
                new Object[]{"new", "جديد", 3L}));

        Patient patient = new Patient();
        patient.setName("Mohamed Ahmed");
        Billing billing = new Billing();
        billing.setAmount(450L);
        billing.setPatient(patient);
        billing.setCreatedAt(LocalDateTime.of(2026, 6, 9, 10, 0));
        when(reportRepository.recentBillings(anyInt())).thenReturn(List.of(billing));

        ReportSummaryResponse summary = reportService.getSummary();

        assertThat(summary.getPatientsByGender()).singleElement()
                .satisfies(item -> {
                    assertThat(item.getLabelKey()).isEqualTo("patients.gender.FEMALE");
                    assertThat(item.getCount()).isEqualTo(2L);
                });
        assertThat(summary.getDoctorsBySpeciality()).singleElement()
                .satisfies(item -> {
                    assertThat(item.getLabelEn()).isEqualTo("Cardiology");
                    assertThat(item.getLabelAr()).isEqualTo("أمراض القلب");
                });
        assertThat(summary.getAppointmentsByDoctor()).singleElement()
                .satisfies(item -> assertThat(item.getLabelEn()).isEqualTo("Dr. Sara"));
        assertThat(summary.getAppointmentsByStatus()).singleElement()
                .satisfies(item -> assertThat(item.getLabelEn()).isEqualTo("new"));

        assertThat(summary.getRecentTransactions()).singleElement()
                .satisfies(item -> {
                    assertThat(item.getDate()).isEqualTo("2026-06-09");
                    assertThat(item.getPatientName()).isEqualTo("Mohamed Ahmed");
                    assertThat(item.getAmount()).isEqualTo(450L);
                });
    }

    @Test
    void percentChangeHandlesZeroBaseline() {
        assertThat(ReportService.percentChange(0, 0)).isZero();
        assertThat(ReportService.percentChange(4, 0)).isEqualTo(100.0);
        assertThat(ReportService.percentChange(3, 2)).isEqualTo(50.0);
        assertThat(ReportService.percentChange(1, 3)).isEqualTo(-66.7);
    }

    private void stubEmptyBreakdowns() {
        when(reportRepository.patientRegistrationsSince(any())).thenReturn(List.of());
        when(reportRepository.monthlyRevenueSince(any())).thenReturn(List.of());
        when(reportRepository.patientsByGender()).thenReturn(List.of());
        when(reportRepository.doctorsBySpeciality()).thenReturn(List.of());
        when(reportRepository.topDoctorsByAppointments(anyInt())).thenReturn(List.of());
        when(reportRepository.appointmentsByStatus()).thenReturn(List.of());
        when(reportRepository.recentBillings(anyInt())).thenReturn(List.of());
    }
}
