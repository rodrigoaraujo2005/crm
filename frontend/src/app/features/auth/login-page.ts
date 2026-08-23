import { Component, inject, input, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { MatButtonModule } from '@angular/material/button';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatIconModule } from '@angular/material/icon';
import { MatInputModule } from '@angular/material/input';
import { MatProgressSpinnerModule } from '@angular/material/progress-spinner';
import { Router } from '@angular/router';

import { AuthService } from '../../core/auth/auth.service';
import { ApiError } from '../../core/http/api-error';
import { firstErrorMessage } from '../form-errors';

@Component({
  selector: 'app-login-page',
  imports: [
    ReactiveFormsModule,
    MatFormFieldModule,
    MatInputModule,
    MatButtonModule,
    MatIconModule,
    MatProgressSpinnerModule,
  ],
  templateUrl: './login-page.html',
  styleUrl: './login-page.scss',
})
export class LoginPage {
  private readonly auth = inject(AuthService);
  private readonly router = inject(Router);
  private readonly formBuilder = inject(FormBuilder);

  /** Vindos da query string: para onde voltar, e se a sessão expirou. */
  readonly redirectTo = input<string | undefined>();
  readonly expired = input<string | undefined>();

  protected readonly errorOf = firstErrorMessage;
  protected readonly submitting = signal(false);
  protected readonly loginError = signal<string | null>(null);

  protected readonly form = this.formBuilder.group({
    email: ['', [Validators.required, Validators.email]],
    password: ['', Validators.required],
  });

  protected submit(): void {
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }

    this.submitting.set(true);
    this.loginError.set(null);

    const { email, password } = this.form.getRawValue();
    this.auth.login(email!, password!).subscribe({
      next: () => {
        void this.router.navigateByUrl(this.redirectTo() ?? '/dashboard');
      },
      error: (error: unknown) => {
        this.submitting.set(false);
        // O backend não distingue e-mail inexistente de senha errada; a tela repete essa postura.
        this.loginError.set(
          error instanceof ApiError && error.status === 401
            ? 'E-mail ou senha inválidos.'
            : error instanceof ApiError
              ? error.detail
              : 'Não foi possível entrar. Tente novamente.',
        );
      },
    });
  }
}
