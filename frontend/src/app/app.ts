import { BreakpointObserver, Breakpoints } from '@angular/cdk/layout';
import { Component, computed, inject, signal, viewChild } from '@angular/core';
import { toSignal } from '@angular/core/rxjs-interop';
import { MatButtonModule } from '@angular/material/button';
import { MatIconModule } from '@angular/material/icon';
import { MatListModule } from '@angular/material/list';
import { MatSidenav, MatSidenavModule } from '@angular/material/sidenav';
import { MatToolbarModule } from '@angular/material/toolbar';
import { RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';
import { map } from 'rxjs';

interface NavItem {
  path: string;
  label: string;
  icon: string;
}

/**
 * Shell da aplicação: barra superior e navegação lateral.
 *
 * A sidenav muda de comportamento conforme a largura: fixa ao lado do conteúdo no desktop, e
 * sobreposta com fechamento automático no celular. O enunciado pede adaptação a desktop e a
 * dispositivos móveis, e uma gaveta fixa engoliria a tela num aparelho pequeno.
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
  ],
  templateUrl: './app.html',
  styleUrl: './app.scss',
})
export class App {
  private readonly breakpoints = inject(BreakpointObserver);
  private readonly sidenav = viewChild<MatSidenav>('sidenav');

  protected readonly title = signal('CRM Ímpar');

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

  protected toggleSidenav(): void {
    void this.sidenav()?.toggle();
  }

  /** No celular a gaveta cobre o conteúdo; navegar sem fechá-la deixaria a página escondida. */
  protected closeOnHandset(): void {
    if (this.isHandset()) {
      void this.sidenav()?.close();
    }
  }
}
