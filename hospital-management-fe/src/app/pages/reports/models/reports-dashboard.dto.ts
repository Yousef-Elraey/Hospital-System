export interface KpiSummary {
  totalPatients: number;
  totalDoctors: number;
  totalAppointments: number;
  monthlyRevenue: number;
  patientTrend: number;
  doctorTrend: number;
  appointmentTrend: number;
  revenueTrend: number;
}

export interface MonthlyCount {
  monthKey: string;
  count: number;
}

export interface CategoryCount {
  /** Translation key, used for values that are not stored in the database (e.g. gender). */
  labelKey?: string;
  labelEn?: string;
  labelAr?: string;
  count: number;
}

export interface MonthlyRevenue {
  monthKey: string;
  revenue: number;
}

export interface RecentTransaction {
  date: string;
  patientName: string;
  amount: number;
}

export interface ReportsDashboard {
  kpis: KpiSummary;
  patientRegistrations: MonthlyCount[];
  patientsByGender: CategoryCount[];
  doctorsBySpeciality: CategoryCount[];
  appointmentsByDoctor: CategoryCount[];
  monthlyRevenue: MonthlyRevenue[];
  appointmentsByStatus: CategoryCount[];
  recentTransactions: RecentTransaction[];
}
