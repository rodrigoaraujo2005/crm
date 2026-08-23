import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { provideZonelessChangeDetection } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import { provideRouter, Router } from '@angular/router';

import { AuthService } from './auth.service';

describe('AuthService', () => {
  let service: AuthService;
  let http: HttpTestingController;
  let router: Router;

  beforeEach(() => {
    localStorage.clear();
    TestBed.resetTestingModule();
    TestBed.configureTestingModule({
      providers: [
        provideZonelessChangeDetection(),
        provideRouter([]),
        provideHttpClient(),
        provideHttpClientTesting(),
      ],
    });
    service = TestBed.inject(AuthService);
    http = TestBed.inject(HttpTestingController);
    router = TestBed.inject(Router);
  });

  afterEach(() => {
    http.verify();
    localStorage.clear();
  });

  it('começa sem sessão', () => {
    expect(service.isAuthenticated()).toBe(false);
    expect(service.getToken()).toBeNull();
    expect(service.user()).toBeNull();
  });

  it('guarda token e usuário após o login', () => {
    service.login('operador@impar.local', 'senha').subscribe();

    const request = http.expectOne('/api/v1/auth/login');
    expect(request.request.method).toBe('POST');
    request.flush({
      token: 'jwt-de-teste',
      expiresIn: 7200,
      user: { email: 'operador@impar.local', name: 'Operador' },
    });

    expect(service.isAuthenticated()).toBe(true);
    expect(service.getToken()).toBe('jwt-de-teste');
    expect(service.user()?.name).toBe('Operador');
    // Persistido para sobreviver ao recarregamento da página.
    expect(localStorage.getItem('crm.token')).toBe('jwt-de-teste');
  });

  it('restaura a sessão a partir do localStorage', () => {
    localStorage.setItem('crm.token', 'jwt-salvo');
    localStorage.setItem('crm.user', JSON.stringify({ email: 'a@b.com', name: 'Ana' }));
    TestBed.resetTestingModule();
    TestBed.configureTestingModule({
      providers: [
        provideZonelessChangeDetection(),
        provideRouter([]),
        provideHttpClient(),
        provideHttpClientTesting(),
      ],
    });

    const restored = TestBed.inject(AuthService);
    expect(restored.isAuthenticated()).toBe(true);
    expect(restored.user()?.name).toBe('Ana');
    http = TestBed.inject(HttpTestingController);
  });

  it('sobrevive a um usuário corrompido no localStorage', () => {
    // JSON quebrado não pode impedir a aplicação de subir.
    localStorage.setItem('crm.token', 'jwt-salvo');
    localStorage.setItem('crm.user', '{isso nao e json');
    TestBed.resetTestingModule();
    TestBed.configureTestingModule({
      providers: [
        provideZonelessChangeDetection(),
        provideRouter([]),
        provideHttpClient(),
        provideHttpClientTesting(),
      ],
    });

    const restored = TestBed.inject(AuthService);
    expect(restored.user()).toBeNull();
    http = TestBed.inject(HttpTestingController);
  });

  it('limpa a sessão e leva ao login no logout', () => {
    localStorage.setItem('crm.token', 'jwt-salvo');
    const navigate = vi.spyOn(router, 'navigate').mockResolvedValue(true);

    service.logout();

    expect(service.isAuthenticated()).toBe(false);
    expect(localStorage.getItem('crm.token')).toBeNull();
    expect(navigate).toHaveBeenCalledWith(['/login'], {});
  });

  it('sinaliza sessão expirada quando o logout vem de um 401', () => {
    const navigate = vi.spyOn(router, 'navigate').mockResolvedValue(true);

    service.logout(true);

    expect(navigate).toHaveBeenCalledWith(['/login'], { queryParams: { expired: '1' } });
  });
});
