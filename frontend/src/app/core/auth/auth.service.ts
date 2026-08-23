import { HttpClient } from '@angular/common/http';
import { computed, inject, Injectable, signal } from '@angular/core';
import { Router } from '@angular/router';
import { Observable, tap } from 'rxjs';

export interface AuthUser {
  email: string;
  name: string;
}

interface LoginResponse {
  token: string;
  expiresIn: number;
  user: AuthUser;
}

const TOKEN_KEY = 'crm.token';
const USER_KEY = 'crm.user';

/**
 * Sessão do usuário.
 *
 * <p>O token fica em `localStorage` para sobreviver ao recarregamento da página. Isso o expõe a
 * XSS — a alternativa mais segura seria um cookie `HttpOnly` + `SameSite`, que exigiria CSRF token
 * e sessão do lado do servidor. Para o escopo deste teste a troca foi aceita conscientemente, e a
 * mitigação é a CSP restritiva do nginx, que bloqueia script de terceiros. Registrado como L-09.
 */
@Injectable({ providedIn: 'root' })
export class AuthService {
  private readonly http = inject(HttpClient);
  private readonly router = inject(Router);

  private readonly token = signal<string | null>(readStorage(TOKEN_KEY));
  private readonly currentUser = signal<AuthUser | null>(readJson<AuthUser>(USER_KEY));

  readonly user = this.currentUser.asReadonly();
  readonly isAuthenticated = computed(() => this.token() !== null);

  getToken(): string | null {
    return this.token();
  }

  login(email: string, password: string): Observable<LoginResponse> {
    return this.http
      .post<LoginResponse>('/api/v1/auth/login', { email, password })
      .pipe(tap((response) => this.startSession(response)));
  }

  private startSession(response: LoginResponse): void {
    this.token.set(response.token);
    this.currentUser.set(response.user);
    writeStorage(TOKEN_KEY, response.token);
    writeStorage(USER_KEY, JSON.stringify(response.user));
  }

  /**
   * Encerra a sessão local.
   *
   * @param expired quando verdadeiro, leva para o login com aviso de sessão expirada — é o caminho
   *   usado pelo interceptor ao receber 401.
   */
  logout(expired = false): void {
    this.token.set(null);
    this.currentUser.set(null);
    removeStorage(TOKEN_KEY);
    removeStorage(USER_KEY);
    void this.router.navigate(['/login'], expired ? { queryParams: { expired: '1' } } : {});
  }
}

// O acesso ao localStorage é protegido: em janela anônima ou com cookies bloqueados, ler ou
// escrever pode lançar, e uma exceção aqui derrubaria a inicialização da aplicação.
function readStorage(key: string): string | null {
  try {
    return localStorage.getItem(key);
  } catch {
    return null;
  }
}

function readJson<T>(key: string): T | null {
  const raw = readStorage(key);
  if (!raw) {
    return null;
  }
  try {
    return JSON.parse(raw) as T;
  } catch {
    return null;
  }
}

function writeStorage(key: string, value: string): void {
  try {
    localStorage.setItem(key, value);
  } catch {
    // Sessão continua válida em memória até o próximo recarregamento.
  }
}

function removeStorage(key: string): void {
  try {
    localStorage.removeItem(key);
  } catch {
    // nada a fazer
  }
}
