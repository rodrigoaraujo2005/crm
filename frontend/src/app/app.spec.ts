import { provideHttpClient } from '@angular/common/http';
import { provideHttpClientTesting } from '@angular/common/http/testing';
import { provideZonelessChangeDetection } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';

import { App } from './app';

/**
 * O shell tem dois estados: sem sessão mostra apenas o conteúdo (a tela de login), e com sessão
 * mostra a navegação. O `AuthService` decide isso a partir do token no `localStorage`, então é ele
 * que os testes manipulam — sem stub, exercitando o caminho real.
 */
async function createApp() {
  await TestBed.configureTestingModule({
    imports: [App],
    providers: [
      provideZonelessChangeDetection(),
      provideRouter([]),
      provideHttpClient(),
      provideHttpClientTesting(),
    ],
  }).compileComponents();

  const fixture = TestBed.createComponent(App);
  await fixture.whenStable();
  return fixture;
}

describe('App', () => {
  beforeEach(() => {
    localStorage.clear();
    TestBed.resetTestingModule();
  });

  afterEach(() => localStorage.clear());

  it('deve criar o shell da aplicação', async () => {
    const fixture = await createApp();
    expect(fixture.componentInstance).toBeTruthy();
  });

  it('não exibe navegação quando não há sessão', async () => {
    const fixture = await createApp();
    const compiled = fixture.nativeElement as HTMLElement;

    // A tela de login não pode oferecer atalhos para áreas que exigem autenticação.
    expect(compiled.querySelector('mat-toolbar')).toBeNull();
    expect(compiled.querySelector('mat-sidenav')).toBeNull();
    expect(compiled.querySelector('router-outlet')).not.toBeNull();
  });

  it('exibe a navegação e o usuário quando há sessão', async () => {
    localStorage.setItem('crm.token', 'token-de-teste');
    localStorage.setItem(
      'crm.user',
      JSON.stringify({ email: 'operador@impar.local', name: 'Ana Souza' }),
    );

    const fixture = await createApp();
    const compiled = fixture.nativeElement as HTMLElement;

    expect(compiled.querySelector('mat-toolbar')?.textContent).toContain('CRM Ímpar');
    expect(compiled.querySelectorAll('mat-nav-list a').length).toBe(4);
    // Iniciais do nome, e não um ícone genérico.
    expect(compiled.querySelector('.avatar')?.textContent?.trim()).toBe('AS');
  });
});
