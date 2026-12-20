import { Component, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { ActivatedRoute, Router } from '@angular/router';
import { FormsModule, NgForm } from '@angular/forms';
import { TranslateModule } from '@ngx-translate/core';
import { NgSelectModule } from '@ng-select/ng-select';
import { AppointmentService } from '../../services/appointment.service';
import { DoctorService } from '../../../doctors/services/doctor.service';
import { PatientService } from '../../../patients/services/patient.service';
import type { AppointmentType } from '../../models/request/appointment-type.dto';
import type { BookAppointmentRequest } from '../../models/request/book-appointment-request.dto';
import type { AvailableSlotResponse } from '../../models/response/available-slot-response.dto';
import type { DoctorResponse } from '../../../doctors/models/response/doctor-response.dto';
import type { PatientResponse } from '../../../patients/models/response/patient-response.dto';
import { PageHeaderComponent } from '../../../../core/components/page-header/page-header.component';
import { LocaleService } from '../../../../core/services/locale.service';
import { AppointmentDetailsFormComponent } from '../appointment-details-form/appointment-details-form.component';
import { RequiredFormLabelComponent } from '../../../../core/components/required-form-label/required-form-label.component';
import { DROPDOWN_FETCH_SIZE } from '../../../../core/utils/list-pagination';

@Component({
  selector: 'app-appointments-add',
  standalone: true,
  imports: [
    CommonModule,
    FormsModule,
    TranslateModule,
    PageHeaderComponent,
    NgSelectModule,
    AppointmentDetailsFormComponent,
    RequiredFormLabelComponent,
  ],
  templateUrl: './appointments-add.component.html',
  styleUrls: ['./appointments-add.component.css'],
})
export class AppointmentsAddComponent implements OnInit {
  doctors: DoctorResponse[] = [];
  patients: PatientResponse[] = [];
  doctorSelectOptions: { value: number; label: string }[] = [];
  patientSelectOptions: { value: number; label: string }[] = [];
  model: {
    doctorId: number | null;
    patientId: number | null;
    appointmentType: AppointmentType;
  } = { doctorId: null, patientId: null, appointmentType: 'INITIAL_CONSULTATION' };
  slotId: number | undefined = undefined;
  appointmentTiming = '';
  selectedSlot: AvailableSlotResponse | null = null;
  selectedPatient: { id: number; name: string; phone: string } | null = null;

  constructor(
    private appointmentService: AppointmentService, private doctorService: DoctorService, private patientService: PatientService,
    private router: Router,
    private route: ActivatedRoute,
    public locale: LocaleService,
  ) {}

  ngOnInit(): void {
    const qp = this.route.snapshot.queryParamMap;
    const idStr = qp.get('patientId');
    const id = idStr ? Number(idStr) : null;
    if (id && !Number.isNaN(id)) {
      this.selectedPatient = {
        id,
        name: qp.get('patientName') ?? '',
        phone: qp.get('patientPhone') ?? '',
      };
      this.model.patientId = id;
    }
    this.doctorService.getDoctors({ page: 0, size: DROPDOWN_FETCH_SIZE }).subscribe((response) => {
      this.doctors = response.data ?? [];
      this.doctorSelectOptions = this.doctors.map((x) => ({
        value: x.id!,
        label: `${x.name}`,
      }));
    });
    this.patientService.getPatients({ page: 0, size: DROPDOWN_FETCH_SIZE }).subscribe((response) => {
      this.patients = response.data ?? [];
      this.patientSelectOptions = this.patients.map((x) => ({ value: x.id!, label: x.name }));
    });
  }

  onSlotSelected(slot: AvailableSlotResponse | null): void {
    this.selectedSlot = slot;
    this.slotId = slot?.id;
    this.appointmentTiming = slot ? `${slot.day}T${slot.start.slice(0, 5)}` : '';
    if (slot?.appointmentType) this.model.appointmentType = slot.appointmentType;
  }

  bookWithoutPaid(form: NgForm): void {
    this.bookInternal(form, false);
  }

  bookWithPaid(form: NgForm): void {
    this.bookInternal(form, true);
  }

  private bookInternal(form: NgForm, paid: boolean): void {
    if (form.invalid) {
      form.control.markAllAsTouched();
      return;
    }
    if (!this.selectedSlot || !this.appointmentTiming) {
      form.control.markAllAsTouched();
      return;
    }
    const request: BookAppointmentRequest = {
      patientId: this.model.patientId ?? undefined,
      doctorId: this.model.doctorId!,
      appointmentTiming: this.appointmentTiming,
      appointmentType: this.model.appointmentType,
      timeSlotsId: this.selectedSlot.id,
      statusId: 'PENDING',
    };
    const call = paid ? this.appointmentService.bookAppointmentWithPaid(request) : this.appointmentService.bookAppointment(request);
    call.subscribe({
      next: () => this.router.navigate(['/appointments']),
    });
  }

  cancel(): void {
    this.router.navigate(['/appointments']);
  }
}
