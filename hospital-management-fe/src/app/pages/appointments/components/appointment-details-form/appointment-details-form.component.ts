import { CommonModule } from '@angular/common';
import {
  Component,
  EventEmitter,
  Input,
  OnChanges,
  OnDestroy,
  Output,
  SimpleChanges,
} from '@angular/core';
import { ControlContainer, FormsModule, NgForm } from '@angular/forms';
import { TranslateModule, TranslateService } from '@ngx-translate/core';
import { NgSelectModule } from '@ng-select/ng-select';
import { Subject, catchError, map, of, switchMap, takeUntil } from 'rxjs';
import { RequiredFormLabelComponent } from '../../../../core/components/required-form-label/required-form-label.component';
import { LocaleService } from '../../../../core/services/locale.service';
import { formatDateDisplay } from '../../../../core/utils/display-date';
import { AppointmentService } from '../../services/appointment.service';
import type { AvailableSlotResponse } from '../../models/response/available-slot-response.dto';

interface SlotOption {
  value: number;
  label: string;
  slot: AvailableSlotResponse;
}

@Component({
  selector: 'app-appointment-details-form',
  standalone: true,
  imports: [
    CommonModule,
    FormsModule,
    TranslateModule,
    NgSelectModule,
    RequiredFormLabelComponent,
  ],
  viewProviders: [{ provide: ControlContainer, useExisting: NgForm }],
  templateUrl: './appointment-details-form.component.html',
})
export class AppointmentDetailsFormComponent implements OnChanges, OnDestroy {
  @Input({ required: true }) doctorSelectOptions!: { value: number; label: string }[];
  readonly appointmentTypeOptions: { value: 'INITIAL_CONSULTATION' | 'FOLLOW_UP_CONSULTATION'; labelKey: string }[] = [
    { value: 'INITIAL_CONSULTATION', labelKey: 'appointments.appointmentType.INITIAL_CONSULTATION' },
    { value: 'FOLLOW_UP_CONSULTATION', labelKey: 'appointments.appointmentType.FOLLOW_UP_CONSULTATION' },
  ];

  @Input() doctorId: number | null | undefined = null;
  @Output() doctorIdChange = new EventEmitter<number | null | undefined>();

  @Input() appointmentType: 'INITIAL_CONSULTATION' | 'FOLLOW_UP_CONSULTATION' | null | undefined = 'INITIAL_CONSULTATION';
  @Output() appointmentTypeChange = new EventEmitter<'INITIAL_CONSULTATION' | 'FOLLOW_UP_CONSULTATION' | null | undefined>();

  @Input() slotId: number | undefined = undefined;
  @Output() slotIdChange = new EventEmitter<number | undefined>();
  @Output() slotSelected = new EventEmitter<AvailableSlotResponse | null>();

  /**
   * Optional booked slot to include in the availability query (used when
   * editing an appointment so its current slot can remain selected).
   */
  @Input() includeSlotId: number | null | undefined = null;

  /** ngModel control names to avoid collisions between pages */
  @Input() doctorName = 'doctorId';
  @Input() appointmentTypeName = 'appointmentType';
  @Input() slotName = 'timeSlotId';

  /** ids for accessibility */
  @Input() doctorInputId = 'apptDoctor';
  @Input() slotInputId = 'apptTimeSlot';
  @Input() appointmentTypeInputId = 'apptType';

  /** Parent form submission state (template-driven forms). */
  @Input() submitted = false;

  slotOptions: SlotOption[] = [];
  slotsLoading = false;
  slotsLoaded = false;
  slotsLoadFailed = false;

  private allSlots: AvailableSlotResponse[] = [];
  private readonly destroy$ = new Subject<void>();
  private readonly doctorId$ = new Subject<number>();

  constructor(
    private readonly appointmentService: AppointmentService,
    private readonly translate: TranslateService,
    public readonly locale: LocaleService,
  ) {
    this.doctorId$
      .pipe(
        switchMap((doctorId) =>
          doctorId
            ? this.appointmentService.getAvailableSlots(doctorId, this.includeSlotId).pipe(
                map((slots) => ({ slots: slots ?? [], failed: false })),
                catchError(() => of({ slots: [] as AvailableSlotResponse[], failed: true })),
              )
            : of({ slots: [] as AvailableSlotResponse[], failed: false }),
        ),
        takeUntil(this.destroy$),
      )
      .subscribe(({ slots, failed }) => {
        this.allSlots = slots;
        this.slotsLoading = false;
        this.slotsLoaded = true;
        this.slotsLoadFailed = failed;
        this.rebuildOptions();
      });

    this.translate.onLangChange.pipe(takeUntil(this.destroy$)).subscribe(() => this.rebuildOptions());
  }

  ngOnChanges(changes: SimpleChanges): void {
    if (changes['doctorId'] || (changes['includeSlotId'] && this.doctorId)) {
      this.onDoctorChanged();
    } else if (changes['appointmentType']) {
      this.rebuildOptions();
    }
  }

  ngOnDestroy(): void {
    this.destroy$.next();
    this.destroy$.complete();
  }

  onSlotChange(slotId: number | null | undefined): void {
    const option = this.slotOptions.find((o) => o.value === slotId) ?? null;
    this.slotIdChange.emit(option?.value);
    this.slotSelected.emit(option?.slot ?? null);
  }

  private onDoctorChanged(): void {
    this.allSlots = [];
    this.slotOptions = [];
    this.slotsLoaded = false;
    this.slotsLoadFailed = false;
    if (!this.doctorId) {
      this.slotsLoading = false;
      this.clearSlotSelection();
      return;
    }
    this.slotsLoading = true;
    this.doctorId$.next(this.doctorId);
  }

  private rebuildOptions(): void {
    const type = this.appointmentType;
    const slots = type
      ? this.allSlots.filter((slot) => !slot.appointmentType || slot.appointmentType === type)
      : this.allSlots;
    this.slotOptions = slots.map((slot) => ({
      value: slot.id,
      label: this.slotLabel(slot),
      slot,
    }));
    if (this.slotId != null && !this.slotOptions.some((o) => o.value === this.slotId)) {
      this.clearSlotSelection();
    }
  }

  private clearSlotSelection(): void {
    if (this.slotId == null) return;
    this.slotId = undefined;
    this.slotIdChange.emit(undefined);
    this.slotSelected.emit(null);
  }

  private slotLabel(slot: AvailableSlotResponse): string {
    const day = formatDateDisplay(slot.day, this.locale.currentLang);
    const start = (slot.start ?? '').slice(0, 5);
    const end = (slot.end ?? '').slice(0, 5);
    return end ? `${day} · ${start} – ${end}` : `${day} · ${start}`;
  }
}
