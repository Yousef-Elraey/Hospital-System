import type { AuditFields } from '../../../common/models/audit-fields.dto';
import type { AppointmentType } from '../request/appointment-type.dto';

export interface AppointmentResponse extends AuditFields {
  id: number;
  timing: string;
  appointmentType?: AppointmentType;
  doctorId: number;
  patientId: number;
  statusId?: number;
  statusName?: string;
  timeSlotsId?: number | null;
}
