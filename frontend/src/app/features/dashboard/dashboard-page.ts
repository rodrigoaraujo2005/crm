import { HttpClient } from '@angular/common/http';
import { Component, inject, signal } from '@angular/core';
import { MatCardModule } from '@angular/material/card';
import { MatProgressSpinnerModule } from '@angular/material/progress-spinner';

/**
 * Placeholder da fase F0.
 *
 * Serve para provar, ponta a ponta, que o Angular servido pelo nginx consegue falar com o
 * backend Spring Boot através do proxy `/api`. Os indicadores reais do dashboard (total de
 * veículos, clientes, oportunidades e resumo por status) chegam na fase F6, consumindo
 * `GET /api/v1/dashboard/summary`.
 */
@Component({
  selector: 'app-dashboard-page',
  imports: [MatCardModule, MatProgressSpinnerModule],
  template: `
    <mat-card appearance="outlined">
      <mat-card-header>
        <mat-card-title>CRM de Venda de Carros</mat-card-title>
        <mat-card-subtitle>Ambiente dockerizado — verificação de conectividade</mat-card-subtitle>
      </mat-card-header>
      <mat-card-content>
        @if (status() === 'loading') {
          <mat-spinner diameter="28" />
        } @else if (status() === 'up') {
          <p class="ok">✅ Backend acessível pelo proxy <code>/api</code>.</p>
        } @else {
          <p class="fail">❌ Backend inacessível. Verifique <code>docker compose ps</code>.</p>
        }
      </mat-card-content>
    </mat-card>
  `,
  styles: `
    :host {
      display: block;
      padding: 1.5rem;
    }
    .ok {
      color: green;
    }
    .fail {
      color: crimson;
    }
  `,
})
export class DashboardPage {
  private readonly http = inject(HttpClient);

  protected readonly status = signal<'loading' | 'up' | 'down'>('loading');

  constructor() {
    this.http.get<{ status: string }>('/api/actuator/health').subscribe({
      next: (res) => this.status.set(res.status === 'UP' ? 'up' : 'down'),
      error: () => this.status.set('down'),
    });
  }
}
