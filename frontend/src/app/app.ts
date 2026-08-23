import { BreakpointObserver, Breakpoints } from '@angular/cdk/layout';
import { Component, computed, inject, signal, viewChild } from '@angular/core';
import { toSignal } from '@angular/core/rxjs-interop';
import { MatButtonModule } from '@angular/material/button';
import { MatIconModule } from '@angular/material/icon';
import { MatListModule } from '@angular/material/list';
import { MatMenuModule } from '@angular/material/menu';
import { MatSidenav, MatSidenavModule } from '@angular/material/sidenav';
import { MatToolbarModule } from '@angular/material/toolbar';
import { RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';
import { map } from 'rxjs';

import { AuthService } from './core/auth/auth.service';

interface NavItem {
  path: string;
  label: string;
  icon: string;
}

/**
 * Shell da aplicação: barra superior, navegação lateral e menu do usuário.
 *
 * A sidenav muda de comportamento conforme a largura: fixa ao lado do conteúdo no desktop, e
 * sobreposta com fechamento automático no celular. O enunciado pede adaptação a desktop e a
 * dispositivos móveis, e uma gaveta fixa engoliria a tela num aparelho pequeno.
 *
 * Sem sessão ativa, apenas o conteúdo é renderizado — a tela de login não deve exibir uma
 * navegação que o visitante ainda não pode usar.
 */
@Component({
  selector: 'app-root',
  imports: [
    RouterOutlet,
    RouterLink,
    RouterLinkActive,
    MatToolbarModule,
    MatSidenavModule,
    MatListModule,
    MatIconModule,
    MatButtonModule,
    MatMenuModule,
  ],
  templateUrl: './app.html',
  styleUrl: './app.scss',
})
export class App {
  private readonly breakpoints = inject(BreakpointObserver);
  private readonly auth = inject(AuthService);
  private readonly sidenav = viewChild<MatSidenav>('sidenav');

  protected readonly title = signal('CRM Ímpar');
  protected readonly isAuthenticated = this.auth.isAuthenticated;
  protected readonly user = this.auth.user;

  protected readonly navItems: readonly NavItem[] = [
    { path: '/dashboard', label: 'Dashboard', icon: 'dashboard' },
    { path: '/vehicles', label: 'Veículos', icon: 'directions_car' },
    { path: '/customers', label: 'Clientes', icon: 'group' },
    { path: '/opportunities', label: 'Oportunidades', icon: 'handshake' },
  ];

  protected readonly isHandset = toSignal(
    this.breakpoints
      .observe([Breakpoints.Handset, Breakpoints.TabletPortrait])
      .pipe(map((result) => result.matches)),
    { initialValue: false },
  );

  protected readonly sidenavMode = computed<'over' | 'side'>(() =>
    this.isHandset() ? 'over' : 'side',
  );
  protected readonly sidenavOpened = computed(() => !this.isHandset());

  /** Iniciais para o avatar do menu de usuário. */
  protected readonly initials = computed(() => {
    const name = this.user()?.name?.trim();
    if (!name) {
      return '?';
    }
    const parts = name.split(/\s+/);
    const first = parts[0]?.[0] ?? '';
    const last = parts.length > 1 ? (parts.at(-1)?.[0] ?? '') : '';
    return (first + last).toUpperCase();
  });

  protected toggleSidenav(): void {
    void this.sidenav()?.toggle();
  }

  /** No celular a gaveta cobre o conteúdo; navegar sem fechá-la deixaria a página escondida. */
  protected closeOnHandset(): void {
    if (this.isHandset()) {
      void this.sidenav()?.close();
    }
  }

  protected logout(): void {
    this.auth.logout();
  }
}
