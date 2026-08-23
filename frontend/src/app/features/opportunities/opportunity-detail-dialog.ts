import { CurrencyPipe, DatePipe } from '@angular/common';
import { Component, inject, signal } from '@angular/core';
import { MatButtonModule } from '@angular/material/button';
import { MAT_DIALOG_DATA, MatDialogModule, MatDialogRef } from '@angular/material/dialog';
import { MatDividerModule } from '@angular/material/divider';
import { MatIconModule } from '@angular/material/icon';
import { MatProgressSpinnerModule } from '@angular/material/progress-spinner';
import { Router } from '@angular/router';

import { OpportunityApi } from '../../core/api/opportunity-api';
import {
  opportunityStatusLabel,
  opportunityStatusTone,
  vehicleStatusLabel,
  vehicleStatusTone,
} from '../../core/labels';
import { Opportunity } from '../../core/models/opportunity';
import { StatusChip } from '../../shared/status-chip';

/** Detalhe da negociação: as duas pontas (cliente e veículo), o valor e as observações. */
@Component({
  selector: 'app-opportunity-detail-dialog',
  imports: [
    MatDialogModule,
    MatButtonModule,
    MatIconModule,
    MatDividerModule,
    MatProgressSpinnerModule,
    CurrencyPipe,
    DatePipe,
    StatusChip,
  ],
  templateUrl: './opportunity-detail-dialog.html',
  styleUrl: '../shared-detail.scss',
})
export class OpportunityDetailDialog {
  private readonly api = inject(OpportunityApi);
  private readonly router = inject(Router);

  protected readonly dialogRef = inject<MatDialogRef<OpportunityDetailDialog>>(MatDialogRef);
  private readonly opportunityId = inject<string>(MAT_DIALOG_DATA);

  protected readonly statusLabel = opportunityStatusLabel;
  protected readonly statusTone = opportunityStatusTone;
  protected readonly vehicleLabel = vehicleStatusLabel;
  protected readonly vehicleTone = vehicleStatusTone;

  protected readonly opportunity = signal<Opportunity | null>(null);
  protected readonly loading = signal(true);
  protected readonly error = signal<string | null>(null);

  constructor() {
    this.api.findById(this.opportunityId).subscribe({
      next: (opportunity) => {
        this.opportunity.set(opportunity);
        this.loading.set(false);
      },
      error: () => {
        this.error.set('Não foi possível carregar a oportunidade.');
        this.loading.set(false);
      },
    });
  }

  protected edit(): void {
    this.dialogRef.close();
    void this.router.navigate(['/opportunities', this.opportunityId, 'edit']);
  }
}
