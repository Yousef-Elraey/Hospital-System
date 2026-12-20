import type { AppointmentType } from '../request/appointment-type.dto';

/** Response of `GET /time-slots/available/{doctorId}`. */
export interface AvailableSlotResponse {
  id: number;
  doctorId: number;
  /** `yyyy-MM-dd` */
  day: string;
  /** `HH:mm[:ss]` */
  start: string;
  /** `HH:mm[:ss]` */
  end: string;
  timeSlotsStatus: 'AVAILABLE' | 'BOOKED' | 'BLOCKED';
  appointmentType: AppointmentType;
}
