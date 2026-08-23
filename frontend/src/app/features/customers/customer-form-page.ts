import { Component, inject, input, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { MatButtonModule } from '@angular/material/button';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatIconModule } from '@angular/material/icon';
import { MatInputModule } from '@angular/material/input';
import { MatProgressSpinnerModule } from '@angular/material/progress-spinner';
import { MatSelectModule } from '@angular/material/select';
import { Router, RouterLink } from '@angular/router';

import { CustomerApi } from '../../core/api/customer-api';
import { ApiError } from '../../core/http/api-error';
import { MAIN_INTEREST_OPTIONS, phoneMask } from '../../core/labels';
import { CustomerRequest } from '../../core/models/customer';
import { NotificationService } from '../../core/notification.service';
import { applyServerErrors, firstErrorMessage } from '../form-errors';

@Component({
  selector: 'app-customer-form-page',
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
  templateUrl: './customer-form-page.html',
  styleUrl: '../shared-form.scss',
})
export class CustomerFormPage {
  private readonly api = inject(CustomerApi);
  private readonly router = inject(Router);
  private readonly notifications = inject(NotificationService);
  private readonly formBuilder = inject(FormBuilder);

  readonly id = input<string | undefined>();

  protected readonly interestOptions = MAIN_INTEREST_OPTIONS;
  protected readonly errorOf = firstErrorMessage;

  protected readonly loading = signal(false);
  protected readonly saving = signal(false);
  protected readonly loadError = signal<string | null>(null);

  protected readonly form = this.formBuilder.group({
    name: ['', [Validators.required, Validators.minLength(3), Validators.maxLength(120)]],
    email: ['', [Validators.required, Validators.email, Validators.maxLength(160)]],
    // A API aceita máscara e normaliza; o padrão aqui só garante que há DDD + número.
    phone: ['', [Validators.required, Validators.pattern(/^\D*(\d\D*){10,11}$/)]],
    mainInterest: [null as string | null, Validators.required],
  });

  constructor() {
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
      next: (customer) => {
        // Vem só com dígitos do banco; exibe formatado para não parecer um dado bruto.
        this.form.patchValue({ ...customer, phone: phoneMask(customer.phone) });
        this.loading.set(false);
      },
      error: (error: unknown) => {
        this.loadError.set(
          error instanceof ApiError && error.isNotFound
            ? 'Este cliente não existe mais.'
            : 'Não foi possível carregar o cliente.',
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
    const payload = this.form.getRawValue() as unknown as CustomerRequest;
    const id = this.id();
    const request$ = id ? this.api.update(id, payload) : this.api.create(payload);

    request$.subscribe({
      next: () => {
        this.notifications.success(id ? 'Cliente atualizado.' : 'Cliente cadastrado.');
        void this.router.navigate(['/customers']);
      },
      error: (error: unknown) => {
        this.saving.set(false);
        if (error instanceof ApiError && error.isValidation) {
          applyServerErrors(this.form, error.fieldErrors);
          this.notifications.error('Corrija os campos destacados.');
          return;
        }
        // E-mail duplicado (P-09) chega como 409: marca o campo em vez de só avisar por cima,
        // porque é ali que o usuário precisa agir.
        if (error instanceof ApiError && error.isConflict) {
          this.form.controls.email.setErrors({ server: error.detail });
          this.form.controls.email.markAsTouched();
          this.notifications.error(error.detail);
          return;
        }
        this.notifications.apiError(error);
      },
    });
  }

  protected cancel(): void {
    void this.router.navigate(['/customers']);
  }
}
