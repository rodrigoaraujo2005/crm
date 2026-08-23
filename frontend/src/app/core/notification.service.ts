import { inject, Injectable } from '@angular/core';
import { MatSnackBar } from '@angular/material/snack-bar';

import { ApiError } from './http/api-error';

/** Mensagens efêmeras de sucesso e de erro, com aparência consistente em toda a aplicação. */
@Injectable({ providedIn: 'root' })
export class NotificationService {
  private readonly snackBar = inject(MatSnackBar);

  success(message: string): void {
    this.snackBar.open(message, 'Fechar', {
      duration: 4000,
      panelClass: 'snack-success',
      horizontalPosition: 'center',
      verticalPosition: 'bottom',
    });
  }

  error(message: string): void {
    // Erro fica mais tempo na tela: o usuário precisa conseguir ler antes de sumir.
    this.snackBar.open(message, 'Fechar', {
      duration: 8000,
      panelClass: 'snack-error',
      horizontalPosition: 'center',
      verticalPosition: 'bottom',
    });
  }

  /** Mostra o erro da API; num 500 acrescenta o traceId, que é o que o suporte precisa. */
  apiError(error: unknown, fallback = 'Não foi possível concluir a operação.'): void {
    if (!(error instanceof ApiError)) {
      this.error(fallback);
      return;
    }
    const suffix = error.traceId ? ` (código ${error.traceId.slice(0, 8)})` : '';
    this.error(error.detail + suffix);
  }
}
