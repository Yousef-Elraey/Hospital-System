import { Component, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { Router, ActivatedRoute, RouterLink } from '@angular/router';
import { FormsModule, NgForm } from '@angular/forms';
import { TranslateModule } from '@ngx-translate/core';
import { NgSelectModule } from '@ng-select/ng-select';
import { AppointmentService } from '../../services/appointment.service';
import { DoctorService } from '../../../doctors/services/doctor.service';
import { PatientService } from '../../../patients/services/patient.service';
import type { UpdateAppointmentRequest } from '../../models/request/update-appointment-request.dto';
import type { AvailableSlotResponse } from '../../models/response/available-slot-response.dto';
import type { DoctorResponse } from '../../../doctors/models/response/doctor-response.dto';
import type { PatientResponse } from '../../../patients/models/response/patient-response.dto';
import { PageHeaderComponent } from '../../../../core/components/page-header/page-header.component';
import { RequiredFormLabelComponent } from '../../../../core/components/required-form-label/required-form-label.component';
import { AppointmentDetailsFormComponent } from '../appointment-details-form/appointment-details-form.component';
import { DROPDOWN_FETCH_SIZE } from '../../../../core/utils/list-pagination';

@Component({
  selector: 'app-appointments-edit',
  standalone: true,
  imports: [
    CommonModule,
    FormsModule,
    TranslateModule,
    RouterLink,
    PageHeaderComponent,
    RequiredFormLabelComponent,
    AppointmentDetailsFormComponent,
    NgSelectModule,
  ],
  templateUrl: './appointments-edit.component.html',
  styleUrls: ['./appointments-edit.component.css'],
})
export class AppointmentsEditComponent implements OnInit {
  id: number | null = null;
  doctors: DoctorResponse[] = [];
  patients: PatientResponse[] = [];
  doctorSelectOptions: { value: number; label: string }[] = [];
  patientSelectOptions: { value: number; label: string }[] = [];
  model: UpdateAppointmentRequest = {
    id: 0,
    timing: '',
    appointmentType: 'INITIAL_CONSULTATION',
    doctorId: 0,
    patientId: 0,
    statusId: 0,
    timeSlotsId: 0,
  };
  slotId: number | undefined = undefined;
  currentSlotId: number | null = null;
  loading = false;

  constructor(
    private appointmentService: AppointmentService,
    private doctorService: DoctorService,
    private patientService: PatientService,
    private router: Router,
    private route: ActivatedRoute,
  ) {}

  ngOnInit(): void {
    const idStr = this.route.snapshot.paramMap.get('id');
    this.id = idStr ? +idStr : null;
    this.doctorService.getDoctors({ page: 0, size: DROPDOWN_FETCH_SIZE }).subscribe((response) => {
      this.doctors = response.data ?? [];
      this.doctorSelectOptions = this.doctors.map((x) => ({
        value: x.id!,
        label: `${x.name} `,
      }));
    });
    this.patientService.getPatients({ page: 0, size: DROPDOWN_FETCH_SIZE }).subscribe((response) => {
      this.patients = response.data ?? [];
      this.patientSelectOptions = this.patients.map((x) => ({ value: x.id!, label: x.name }));
    });
    if (this.id) this.load();
  }

  load(): void {
    if (!this.id) return;
    this.loading = true;
    this.appointmentService.getAppointment(this.id).subscribe({
      next: (data) => {
        this.model = {
          id: data.id,
          timing: data.timing,
          appointmentType: data.appointmentType ?? 'INITIAL_CONSULTATION',
          doctorId: data.doctorId,
          patientId: data.patientId,
          statusId: data.statusId ?? 1,
          timeSlotsId: data.timeSlotsId ?? 0,
        };
        this.slotId = data.timeSlotsId ?? undefined;
        this.currentSlotId = data.timeSlotsId ?? null;
        this.loading = false;
      },
      error: () => {
        this.loading = false;
      },
    });
  }

  onSlotSelected(slot: AvailableSlotResponse | null): void {
    this.slotId = slot?.id;
    this.model.timeSlotsId = slot?.id ?? 0;
    this.model.timing = slot ? `${slot.day}T${slot.start.slice(0, 5)}` : '';
    if (slot?.appointmentType) this.model.appointmentType = slot.appointmentType;
  }

  save(form: NgForm): void {
    if (form.invalid || !this.id) {
      form.control.markAllAsTouched();
      return;
    }
    if (!this.slotId || !this.model.timing) {
      form.control.markAllAsTouched();
      return;
    }
    this.model.id = this.id;
    this.model.timeSlotsId = this.slotId;
    this.appointmentService.updateAppointment(this.model).subscribe({
      next: () => this.router.navigate(['/appointments', this.id]),
    });
  }

  cancel(): void {
    this.router.navigate(['/appointments', this.id]);
  }
}
