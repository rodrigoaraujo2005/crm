import { CurrencyPipe, DecimalPipe } from '@angular/common';
import { Component, computed, inject, signal } from '@angular/core';
import { MatButtonModule } from '@angular/material/button';
import { MatIconModule } from '@angular/material/icon';
import { MatProgressSpinnerModule } from '@angular/material/progress-spinner';
import { RouterLink } from '@angular/router';

import { DashboardApi } from '../../core/api/dashboard-api';
import {
  OPPORTUNITY_STATUS_LABEL,
  OPPORTUNITY_STATUS_TONE,
  VEHICLE_STATUS_LABEL,
  VEHICLE_STATUS_TONE,
} from '../../core/labels';
import { DashboardSummary } from '../../core/models/dashboard';
import { OPPORTUNITY_STATUSES } from '../../core/models/opportunity';
import { VEHICLE_STATUSES } from '../../core/models/vehicle';
import { StatusTone } from '../../shared/status-chip';

/** Uma barra do gráfico de distribuição. */
interface DistributionBar {
  label: string;
  value: number;
  /** Largura relativa à maior barra, em porcentagem. */
  percent: number;
  tone: StatusTone;
}

@Component({
  selector: 'app-dashboard-page',
  imports: [
    RouterLink,
    CurrencyPipe,
    DecimalPipe,
    MatIconModule,
    MatButtonModule,
    MatProgressSpinnerModule,
  ],
  templateUrl: './dashboard-page.html',
  styleUrl: './dashboard-page.scss',
})
export class DashboardPage {
  private readonly api = inject(DashboardApi);

  protected readonly summary = signal<DashboardSummary | null>(null);
  protected readonly loading = signal(true);
  protected readonly error = signal<string | null>(null);

  protected readonly opportunityBars = computed(() =>
    this.toBars(
      OPPORTUNITY_STATUSES,
      this.summary()?.opportunitiesByStatus,
      OPPORTUNITY_STATUS_LABEL,
      OPPORTUNITY_STATUS_TONE,
    ),
  );

  protected readonly vehicleBars = computed(() =>
    this.toBars(
      VEHICLE_STATUSES,
      this.summary()?.vehiclesByStatus,
      VEHICLE_STATUS_LABEL,
      VEHICLE_STATUS_TONE,
    ),
  );

  constructor() {
    this.load();
  }

  protected load(): void {
    this.loading.set(true);
    this.error.set(null);
    this.api.summary().subscribe({
      next: (summary) => {
        this.summary.set(summary);
        this.loading.set(false);
      },
      error: () => {
        this.error.set('Não foi possível carregar os indicadores.');
        this.loading.set(false);
      },
    });
  }

  /**
   * Converte um mapa `status → contagem` nas barras do gráfico.
   *
   * A escala é relativa ao maior valor, e não ao total: com uma distribuição desigual, escalar
   * pelo total deixaria quase todas as barras invisíveis.
   */
  private toBars<T extends string>(
    order: readonly T[],
    counts: Record<T, number> | undefined,
    labels: Record<T, string>,
    tones: Record<T, StatusTone>,
  ): DistributionBar[] {
    if (!counts) {
      return [];
    }
    const max = Math.max(...order.map((key) => counts[key] ?? 0), 1);
    return order.map((key) => ({
      label: labels[key],
      value: counts[key] ?? 0,
      percent: ((counts[key] ?? 0) / max) * 100,
      tone: tones[key],
    }));
  }
}
