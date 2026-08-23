import { Component, computed, inject, input, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { MatButtonModule } from '@angular/material/button';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatIconModule } from '@angular/material/icon';
import { MatInputModule } from '@angular/material/input';
import { MatProgressSpinnerModule } from '@angular/material/progress-spinner';
import { MatSelectModule } from '@angular/material/select';
import { Router, RouterLink } from '@angular/router';
import { forkJoin } from 'rxjs';

import { CustomerApi } from '../../core/api/customer-api';
import { OpportunityApi } from '../../core/api/opportunity-api';
import { VehicleApi } from '../../core/api/vehicle-api';
import { ApiError } from '../../core/http/api-error';
import { OPPORTUNITY_STATUS_OPTIONS, vehicleStatusLabel } from '../../core/labels';
import { Customer } from '../../core/models/customer';
import { OpportunityRequest } from '../../core/models/opportunity';
import { Vehicle } from '../../core/models/vehicle';
import { NotificationService } from '../../core/notification.service';
import { applyServerErrors, firstErrorMessage } from '../form-errors';

@Component({
  selector: 'app-opportunity-form-page',
  imports: [
    ReactiveFormsModule,
    RouterLink,
    MatFormFieldModule,
    MatInputModule,
    MatSelectModule,
    MatButtonModule,
    MatIconModule,
    MatProgressSpinnerModule,
  ],
  templateUrl: './opportunity-form-page.html',
  styleUrl: '../shared-form.scss',
})
export class OpportunityFormPage {
  private readonly api = inject(OpportunityApi);
  private readonly customerApi = inject(CustomerApi);
  private readonly vehicleApi = inject(VehicleApi);
  private readonly router = inject(Router);
  private readonly notifications = inject(NotificationService);
  private readonly formBuilder = inject(FormBuilder);

  readonly id = input<string | undefined>();

  protected readonly statusOptions = OPPORTUNITY_STATUS_OPTIONS;
  protected readonly vehicleStatusLabel = vehicleStatusLabel;
  protected readonly errorOf = firstErrorMessage;

  protected readonly loading = signal(true);
  protected readonly saving = signal(false);
  protected readonly loadError = signal<string | null>(null);

  protected readonly customers = signal<Customer[]>([]);
  protected readonly vehicles = signal<Vehicle[]>([]);
  /** Veículo atualmente vinculado, quando estamos editando. */
  private readonly currentVehicleId = signal<string | null>(null);

  /**
   * Veículos oferecidos no select.
   *
   * Veículo vendido não aceita nova oportunidade (P-03), então some da lista — a exceção é o
   * veículo já vinculado a esta oportunidade, que precisa continuar selecionável para não impedir
   * a edição dos outros campos.
   */
  protected readonly selectableVehicles = computed(() =>
    this.vehicles().filter(
      (vehicle) => vehicle.status !== 'SOLD' || vehicle.id === this.currentVehicleId(),
    ),
  );

  protected readonly form = this.formBuilder.group({
    customerId: [null as string | null, Validators.required],
    vehicleId: [null as string | null, Validators.required],
    status: ['NEW_LEAD', Validators.required],
    proposedValue: [null as number | null, [Validators.required, Validators.min(0)]],
    notes: ['', Validators.maxLength(2000)],
  });

  constructor() {
    this.loadReferenceData();
  }

  protected get isEdit(): boolean {
    return !!this.id();
  }

  /**
   * Carrega clientes e veículos antes de exibir o formulário.
   *
   * Os dois selects precisam estar preenchidos quando o `patchValue` da edição rodar; caso
   * contrário o Material não encontra a opção correspondente e o campo aparece vazio, como se o
   * vínculo tivesse sumido.
   */
  private loadReferenceData(): void {
    forkJoin({
      customers: this.customerApi.search({}, { size: 200, sort: 'name,asc' }),
      vehicles: this.vehicleApi.search({}, { size: 200, sort: 'brand,asc' }),
    }).subscribe({
      next: ({ customers, vehicles }) => {
        this.customers.set(customers.content);
        this.vehicles.set(vehicles.content);

        const id = this.id();
        if (id) {
          this.loadExisting(id);
        } else {
          this.loading.set(false);
        }
      },
      error: () => {
        this.loadError.set('Não foi possível carregar clientes e veículos.');
        this.loading.set(false);
      },
    });
  }

  private loadExisting(id: string): void {
    this.api.findById(id).subscribe({
      next: (opportunity) => {
        this.currentVehicleId.set(opportunity.vehicle.id);
        this.form.patchValue({
          customerId: opportunity.customer.id,
          vehicleId: opportunity.vehicle.id,
          status: opportunity.status,
          proposedValue: opportunity.proposedValue,
          notes: opportunity.notes ?? '',
        });
        this.loading.set(false);
      },
      error: (error: unknown) => {
        this.loadError.set(
          error instanceof ApiError && error.isNotFound
            ? 'Esta oportunidade não existe mais.'
            : 'Não foi possível carregar a oportunidade.',
        );
        this.loading.set(false);
      },
    });
  }

  protected save(): void {
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }

    this.saving.set(true);
    const payload = this.form.getRawValue() as unknown as OpportunityRequest;
    const id = this.id();
    const request$ = id ? this.api.update(id, payload) : this.api.create(payload);

    request$.subscribe({
      next: () => {
        this.notifications.success(id ? 'Oportunidade atualizada.' : 'Oportunidade cadastrada.');
        void this.router.navigate(['/opportunities']);
      },
      error: (error: unknown) => {
        this.saving.set(false);
        if (error instanceof ApiError && error.isValidation) {
          applyServerErrors(this.form, error.fieldErrors);
          this.notifications.error('Corrija os campos destacados.');
          return;
        }
        // 409 aqui é P-03: o veículo foi vendido entre o carregamento da tela e o envio.
        if (error instanceof ApiError && error.isConflict) {
          this.form.controls.vehicleId.setErrors({ server: error.detail });
          this.form.controls.vehicleId.markAsTouched();
          this.notifications.error(error.detail);
          return;
        }
        this.notifications.apiError(error);
      },
    });
  }

  protected cancel(): void {
    void this.router.navigate(['/opportunities']);
  }
}
