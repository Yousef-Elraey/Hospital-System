package com.hospital.report.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.List;

@Getter
@Setter
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class ReportSummaryResponse {

    private KpiSummary kpis;
    private List<MonthlyCount> patientRegistrations;
    private List<CategoryCount> patientsByGender;
    private List<CategoryCount> doctorsBySpeciality;
    private List<CategoryCount> appointmentsByDoctor;
    private List<MonthlyRevenue> monthlyRevenue;
    private List<CategoryCount> appointmentsByStatus;
    private List<RecentTransaction> recentTransactions;

    @Getter
    @Setter
    @Builder
    @AllArgsConstructor
    @NoArgsConstructor
    public static class KpiSummary {
        private long totalPatients;
        private long totalDoctors;
        private long totalAppointments;
        private long monthlyRevenue;
        private double patientTrend;
        private double doctorTrend;
        private double appointmentTrend;
        private double revenueTrend;
    }

    @Getter
    @Setter
    @Builder
    @AllArgsConstructor
    @NoArgsConstructor
    public static class MonthlyCount {
        private String monthKey;
        private long count;
    }

    @Getter
    @Setter
    @Builder
    @AllArgsConstructor
    @NoArgsConstructor
    public static class CategoryCount {
        /**
         * Translation key for values that are not stored in the database (e.g. gender).
         */
        private String labelKey;
        private String labelEn;
        private String labelAr;
        private long count;
    }

    @Getter
    @Setter
    @Builder
    @AllArgsConstructor
    @NoArgsConstructor
    public static class MonthlyRevenue {
        private String monthKey;
        private long revenue;
    }

    @Getter
    @Setter
    @Builder
    @AllArgsConstructor
    @NoArgsConstructor
    public static class RecentTransaction {
        private String date;
        private String patientName;
        private long amount;
    }
}
