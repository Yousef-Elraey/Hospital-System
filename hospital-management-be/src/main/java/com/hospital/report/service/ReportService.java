package com.hospital.report.service;

import com.hospital.billing.entity.Billing;
import com.hospital.patient.entity.Gender;
import com.hospital.report.dto.response.ReportSummaryResponse;
import com.hospital.report.dto.response.ReportSummaryResponse.CategoryCount;
import com.hospital.report.dto.response.ReportSummaryResponse.KpiSummary;
import com.hospital.report.dto.response.ReportSummaryResponse.MonthlyCount;
import com.hospital.report.dto.response.ReportSummaryResponse.MonthlyRevenue;
import com.hospital.report.dto.response.ReportSummaryResponse.RecentTransaction;
import com.hospital.report.repository.ReportRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ReportService {

    private static final int REGISTRATION_MONTHS = 12;
    private static final int REVENUE_MONTHS = 6;
    private static final int TOP_DOCTORS_LIMIT = 5;
    private static final int RECENT_TRANSACTION_LIMIT = 6;
    private static final DateTimeFormatter MONTH_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM");

    private final ReportRepository reportRepository;

    public ReportSummaryResponse getSummary() {
        LocalDateTime monthStart = LocalDate.now().withDayOfMonth(1).atStartOfDay();
        LocalDateTime nextMonthStart = monthStart.plusMonths(1);
        LocalDateTime previousMonthStart = monthStart.minusMonths(1);

        long monthlyRevenue = reportRepository.sumBillingBetween(monthStart, nextMonthStart);

        return ReportSummaryResponse.builder()
                .kpis(KpiSummary.builder()
                        .totalPatients(reportRepository.countPatients())
                        .totalDoctors(reportRepository.countDoctors())
                        .totalAppointments(reportRepository.countAppointments())
                        .monthlyRevenue(monthlyRevenue)
                        .patientTrend(percentChange(
                                reportRepository.countPatientsCreatedBetween(monthStart, nextMonthStart),
                                reportRepository.countPatientsCreatedBetween(previousMonthStart, monthStart)))
                        .doctorTrend(percentChange(
                                reportRepository.countDoctorsCreatedBetween(monthStart, nextMonthStart),
                                reportRepository.countDoctorsCreatedBetween(previousMonthStart, monthStart)))
                        .appointmentTrend(percentChange(
                                reportRepository.countAppointmentsCreatedBetween(monthStart, nextMonthStart),
                                reportRepository.countAppointmentsCreatedBetween(previousMonthStart, monthStart)))
                        .revenueTrend(percentChange(
                                monthlyRevenue,
                                reportRepository.sumBillingBetween(previousMonthStart, monthStart)))
                        .build())
                .patientRegistrations(patientRegistrations(monthStart))
                .patientsByGender(genderCounts())
                .doctorsBySpeciality(doctorsBySpeciality())
                .appointmentsByDoctor(appointmentsByDoctor())
                .monthlyRevenue(monthlyRevenue(monthStart))
                .appointmentsByStatus(appointmentsByStatus())
                .recentTransactions(recentTransactions())
                .build();
    }

    private List<MonthlyCount> patientRegistrations(LocalDateTime monthStart) {
        Map<String, Long> counts = new HashMap<>();
        for (Object[] row : reportRepository.patientRegistrationsSince(
                monthStart.minusMonths(REGISTRATION_MONTHS - 1))) {
            counts.put((String) row[0], toLong(row[1]));
        }

        List<MonthlyCount> result = new ArrayList<>(REGISTRATION_MONTHS);
        YearMonth firstMonth = YearMonth.from(monthStart);
        for (int i = REGISTRATION_MONTHS - 1; i >= 0; i--) {
            String monthKey = firstMonth.minusMonths(i).format(MONTH_FORMAT);
            result.add(MonthlyCount.builder()
                    .monthKey(monthKey)
                    .count(counts.getOrDefault(monthKey, 0L))
                    .build());
        }
        return result;
    }

    private List<MonthlyRevenue> monthlyRevenue(LocalDateTime monthStart) {
        Map<String, Long> revenueByMonth = new HashMap<>();
        for (Object[] row : reportRepository.monthlyRevenueSince(
                monthStart.minusMonths(REVENUE_MONTHS - 1))) {
            revenueByMonth.put((String) row[0], toLong(row[1]));
        }

        List<MonthlyRevenue> result = new ArrayList<>(REVENUE_MONTHS);
        YearMonth firstMonth = YearMonth.from(monthStart);
        for (int i = REVENUE_MONTHS - 1; i >= 0; i--) {
            String monthKey = firstMonth.minusMonths(i).format(MONTH_FORMAT);
            result.add(MonthlyRevenue.builder()
                    .monthKey(monthKey)
                    .revenue(revenueByMonth.getOrDefault(monthKey, 0L))
                    .build());
        }
        return result;
    }

    private List<CategoryCount> genderCounts() {
        List<CategoryCount> result = new ArrayList<>();
        for (Object[] row : reportRepository.patientsByGender()) {
            Gender gender = (Gender) row[0];
            result.add(CategoryCount.builder()
                    .labelKey("patients.gender." + gender.name())
                    .count(toLong(row[1]))
                    .build());
        }
        result.sort(Comparator.comparingLong(CategoryCount::getCount).reversed());
        return result;
    }

    private List<CategoryCount> doctorsBySpeciality() {
        List<CategoryCount> result = new ArrayList<>();
        for (Object[] row : reportRepository.doctorsBySpeciality()) {
            result.add(CategoryCount.builder()
                    .labelEn((String) row[0])
                    .labelAr((String) row[1])
                    .count(toLong(row[2]))
                    .build());
        }
        return result;
    }

    private List<CategoryCount> appointmentsByDoctor() {
        List<CategoryCount> result = new ArrayList<>();
        for (Object[] row : reportRepository.topDoctorsByAppointments(TOP_DOCTORS_LIMIT)) {
            String name = (String) row[0];
            result.add(CategoryCount.builder()
                    .labelEn(name)
                    .labelAr(name)
                    .count(toLong(row[1]))
                    .build());
        }
        return result;
    }

    private List<CategoryCount> appointmentsByStatus() {
        List<CategoryCount> result = new ArrayList<>();
        for (Object[] row : reportRepository.appointmentsByStatus()) {
            result.add(CategoryCount.builder()
                    .labelEn((String) row[0])
                    .labelAr((String) row[1])
                    .count(toLong(row[2]))
                    .build());
        }
        return result;
    }

    private List<RecentTransaction> recentTransactions() {
        List<RecentTransaction> result = new ArrayList<>();
        for (Billing billing : reportRepository.recentBillings(RECENT_TRANSACTION_LIMIT)) {
            result.add(RecentTransaction.builder()
                    .date(billing.getCreatedAt() == null ? null : billing.getCreatedAt().toLocalDate().toString())
                    .patientName(billing.getPatient() == null ? null : billing.getPatient().getName())
                    .amount(billing.getAmount() == null ? 0L : billing.getAmount())
                    .build());
        }
        return result;
    }

    private static long toLong(Object value) {
        return value == null ? 0L : ((Number) value).longValue();
    }

    static double percentChange(long current, long previous) {
        if (previous == 0) {
            return current == 0 ? 0 : 100.0;
        }
        double change = (current - previous) * 100.0 / previous;
        return Math.round(change * 10.0) / 10.0;
    }
}
