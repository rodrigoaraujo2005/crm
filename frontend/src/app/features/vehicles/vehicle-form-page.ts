import { Component, inject, input, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { MatButtonModule } from '@angular/material/button';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatIconModule } from '@angular/material/icon';
import { MatInputModule } from '@angular/material/input';
import { MatProgressSpinnerModule } from '@angular/material/progress-spinner';
import { MatSelectModule } from '@angular/material/select';
import { Router, RouterLink } from '@angular/router';

import { VehicleApi } from '../../core/api/vehicle-api';
import { ApiError } from '../../core/http/api-error';
import { VEHICLE_STATUS_OPTIONS } from '../../core/labels';
import { VehicleRequest } from '../../core/models/vehicle';
import { NotificationService } from '../../core/notification.service';
import { applyServerErrors, firstErrorMessage } from '../form-errors';

@Component({
  selector: 'app-vehicle-form-page',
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
  templateUrl: './vehicle-form-page.html',
  styleUrl: '../shared-form.scss',
})
export class VehicleFormPage {
  private readonly api = inject(VehicleApi);
  private readonly router = inject(Router);
  private readonly notifications = inject(NotificationService);
  private readonly formBuilder = inject(FormBuilder);

  /** Preenchido pela rota `vehicles/:id/edit`; ausente na criação. */
  readonly id = input<string | undefined>();

  protected readonly statusOptions = VEHICLE_STATUS_OPTIONS;
  protected readonly errorOf = firstErrorMessage;
  /** Espelha a regra do backend: o modelo do ano seguinte já é vendido no ano corrente. */
  protected readonly maxYear = new Date().getFullYear() + 1;

  protected readonly loading = signal(false);
  protected readonly saving = signal(false);
  protected readonly loadError = signal<string | null>(null);

  protected readonly form = this.formBuilder.group({
    brand: ['', [Validators.required, Validators.minLength(2), Validators.maxLength(60)]],
    model: ['', [Validators.required, Validators.maxLength(80)]],
    modelYear: [
      null as number | null,
      [Validators.required, Validators.min(1900), Validators.max(this.maxYear)],
    ],
    price: [null as number | null, [Validators.required, Validators.min(0)]],
    color: ['', [Validators.required, Validators.maxLength(40)]],
    mileage: [null as number | null, [Validators.required, Validators.min(0)]],
    status: ['AVAILABLE', Validators.required],
  });

  constructor() {
    // `input()` já está resolvido na construção porque a rota usa withComponentInputBinding.
    const id = this.id();
    if (id) {
      this.loadExisting(id);
    }
  }

  protected get isEdit(): boolean {
    return !!this.id();
  }

  private loadExisting(id: string): void {
    this.loading.set(true);
    this.api.findById(id).subscribe({
      next: (vehicle) => {
        this.form.patchValue(vehicle);
        this.loading.set(false);
      },
      error: (error: unknown) => {
        this.loadError.set(
          error instanceof ApiError && error.isNotFound
            ? 'Este veículo não existe mais.'
            : 'Não foi possível carregar o veículo.',
        );
        this.loading.set(false);
      },
    });
  }

  protected save(): void {
    if (this.form.invalid) {
      // Sem isso, um campo nunca tocado fica inválido e silencioso — o usuário clica em salvar e
      // nada acontece, sem explicação.
      this.form.markAllAsTouched();
      return;
    }

    this.saving.set(true);
    const payload = this.form.getRawValue() as unknown as VehicleRequest;
    const id = this.id();
    const request$ = id ? this.api.update(id, payload) : this.api.create(payload);

    request$.subscribe({
      next: () => {
        this.notifications.success(id ? 'Veículo atualizado.' : 'Veículo cadastrado.');
        void this.router.navigate(['/vehicles']);
      },
      error: (error: unknown) => {
        this.saving.set(false);
        // Erro de validação vira marcação campo a campo; o resto vira aviso geral.
        if (error instanceof ApiError && error.isValidation) {
          applyServerErrors(this.form, error.fieldErrors);
          this.notifications.error('Corrija os campos destacados.');
          return;
        }
        this.notifications.apiError(error);
      },
    });
  }

  protected cancel(): void {
    void this.router.navigate(['/vehicles']);
  }
}
