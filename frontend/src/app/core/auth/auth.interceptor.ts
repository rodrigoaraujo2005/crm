import { HttpInterceptorFn } from '@angular/common/http';
import { inject } from '@angular/core';
import { catchError, throwError } from 'rxjs';

import { ApiError } from '../http/api-error';
import { AuthService } from './auth.service';

/** Rotas que não levam token e cujo 401 não significa sessão expirada. */
const PUBLIC_PATHS = ['/api/v1/auth/login'];

/**
 * Anexa o token às requisições e trata a expiração da sessão.
 *
 * <p>Um 401 vindo de qualquer rota protegida significa que o token acabou ou foi revogado: a sessão
 * é encerrada e o usuário vai para o login. O 401 do próprio login é exceção — ali significa
 * credencial errada, e quem trata é a tela.
 */
export const authInterceptor: HttpInterceptorFn = (request, next) => {
  const auth = inject(AuthService);
  const isPublic = PUBLIC_PATHS.some((path) => request.url.startsWith(path));
  const token = auth.getToken();

  const authorized =
    token && !isPublic
      ? request.clone({ setHeaders: { Authorization: `Bearer ${token}` } })
      : request;

  return next(authorized).pipe(
    catchError((error: unknown) => {
      if (!isPublic && error instanceof ApiError && error.status === 401) {
        auth.logout(true);
      }
      return throwError(() => error);
    }),
  );
};
