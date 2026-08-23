import { HttpErrorResponse, HttpInterceptorFn } from '@angular/common/http';
import { catchError, throwError } from 'rxjs';

import { ApiError } from './api-error';

/**
 * Converte todo `HttpErrorResponse` em {@link ApiError} antes de chegar ao componente.
 *
 * Deliberadamente **não** exibe nenhuma mensagem: quem chamou é quem sabe se o erro deve virar um
 * snackbar, marcar campos do formulário ou trocar a tela por um estado de falha. Centralizar a
 * exibição aqui produziria avisos duplicados nas telas que já tratam o erro.
 */
export const errorInterceptor: HttpInterceptorFn = (request, next) =>
  next(request).pipe(
    catchError((error: unknown) =>
      throwError(() => (error instanceof HttpErrorResponse ? ApiError.from(error) : error)),
    ),
  );
