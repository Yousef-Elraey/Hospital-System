import type { AppointmentType } from './appointment-type.dto';

export interface UpdateAppointmentRequest {
  id: number;
  timing: string;
  appointmentType: AppointmentType;
  doctorId: number;
  patientId: number;
  statusId: number;
  timeSlotsId: number;
}
