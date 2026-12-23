import type { AppointmentResponse } from '../models/response/appointment-response.dto';
import { isTodayFromIso } from '../../../core/utils/is-today';

export interface AppointmentTodayStats {
  booked: number;
  paid: number;
  unpaid: number;
  waiting: number;
  completed: number;
}

const EMPTY_STATS: AppointmentTodayStats = {
  booked: 0,
  paid: 0,
  unpaid: 0,
  waiting: 0,
  completed: 0,
};

function normalizeStatus(status?: string): string {
  return (status ?? '').toUpperCase().trim();
}

export function computeAppointmentTodayStats(appointments: AppointmentResponse[]): AppointmentTodayStats {
  const stats = { ...EMPTY_STATS };
  for (const appointment of appointments) {
    if (!isTodayFromIso(appointment.timing)) continue;
    stats.booked++;
    const status = normalizeStatus(appointment.statusName);
    if (status === 'PAID') {
      stats.paid++;
    } else if (['NEW', 'UNPAID', 'NOT_PAID', 'NOTPAID'].includes(status)) {
      stats.unpaid++;
    } else if (['PENDING', 'WAITING'].includes(status)) {
      stats.waiting++;
    } else if (['FINISHED', 'COMPLETED', 'DONE', 'ENDED'].includes(status)) {
      stats.completed++;
    }
  }
  return stats;
}
