import { CurrencyPipe, DatePipe, DecimalPipe } from '@angular/common';
import { Component, inject, signal } from '@angular/core';
import { MatButtonModule } from '@angular/material/button';
import { MAT_DIALOG_DATA, MatDialogModule, MatDialogRef } from '@angular/material/dialog';
import { MatDividerModule } from '@angular/material/divider';
import { MatIconModule } from '@angular/material/icon';
import { MatProgressSpinnerModule } from '@angular/material/progress-spinner';
import { Router } from '@angular/router';

import { OpportunityApi } from '../../core/api/opportunity-api';
import { VehicleApi } from '../../core/api/vehicle-api';
import {
  opportunityStatusLabel,
  opportunityStatusTone,
  vehicleStatusLabel,
  vehicleStatusTone,
} from '../../core/labels';
import { Opportunity } from '../../core/models/opportunity';
import { Vehicle } from '../../core/models/vehicle';
import { StatusChip } from '../../shared/status-chip';

/**
 * Detalhe do veículo em diálogo.
 *
 * O enunciado deixa a forma livre (tela, modal ou drawer); o diálogo mantém o contexto da lista
 * atrás, o que encurta o caminho de consultar vários registros em sequência.
 *
 * Junto do cadastro, lista as oportunidades daquele veículo — é o que explica por que ele está
 * reservado ou vendido.
 */
@Component({
  selector: 'app-vehicle-detail-dialog',
  imports: [
    MatDialogModule,
    MatButtonModule,
    MatIconModule,
    MatDividerModule,
    MatProgressSpinnerModule,
    CurrencyPipe,
    DecimalPipe,
    DatePipe,
    StatusChip,
  ],
  templateUrl: './vehicle-detail-dialog.html',
  styleUrl: '../shared-detail.scss',
})
export class VehicleDetailDialog {
  private readonly vehicleApi = inject(VehicleApi);
  private readonly opportunityApi = inject(OpportunityApi);
  private readonly router = inject(Router);

  protected readonly dialogRef = inject<MatDialogRef<VehicleDetailDialog>>(MatDialogRef);
  private readonly vehicleId = inject<string>(MAT_DIALOG_DATA);

  protected readonly statusLabel = vehicleStatusLabel;
  protected readonly statusTone = vehicleStatusTone;
  protected readonly opportunityLabel = opportunityStatusLabel;
  protected readonly opportunityTone = opportunityStatusTone;

  protected readonly vehicle = signal<Vehicle | null>(null);
  protected readonly opportunities = signal<Opportunity[]>([]);
  protected readonly loading = signal(true);
  protected readonly error = signal<string | null>(null);

  constructor() {
    this.vehicleApi.findById(this.vehicleId).subscribe({
      next: (vehicle) => {
        this.vehicle.set(vehicle);
        this.loading.set(false);
      },
      error: () => {
        this.error.set('Não foi possível carregar o veículo.');
        this.loading.set(false);
      },
    });

    this.opportunityApi.search({ vehicleId: this.vehicleId }, { size: 50 }).subscribe({
      next: (page) => this.opportunities.set(page.content),
      // A lista de oportunidades é complementar: se falhar, o cadastro do veículo ainda é útil.
      error: () => this.opportunities.set([]),
    });
  }

  protected edit(): void {
    this.dialogRef.close();
    void this.router.navigate(['/vehicles', this.vehicleId, 'edit']);
  }
}
