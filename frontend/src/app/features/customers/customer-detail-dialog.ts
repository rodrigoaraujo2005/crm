import { CurrencyPipe, DatePipe } from '@angular/common';
import { Component, inject, signal } from '@angular/core';
import { MatButtonModule } from '@angular/material/button';
import { MAT_DIALOG_DATA, MatDialogModule, MatDialogRef } from '@angular/material/dialog';
import { MatDividerModule } from '@angular/material/divider';
import { MatIconModule } from '@angular/material/icon';
import { MatProgressSpinnerModule } from '@angular/material/progress-spinner';
import { Router } from '@angular/router';

import { CustomerApi } from '../../core/api/customer-api';
import { OpportunityApi } from '../../core/api/opportunity-api';
import {
  mainInterestLabel,
  opportunityStatusLabel,
  opportunityStatusTone,
  phoneMask,
} from '../../core/labels';
import { Customer } from '../../core/models/customer';
import { Opportunity } from '../../core/models/opportunity';
import { StatusChip } from '../../shared/status-chip';

/** Detalhe do cliente, com o histórico de negociações dele. */
@Component({
  selector: 'app-customer-detail-dialog',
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
  templateUrl: './customer-detail-dialog.html',
  styleUrl: '../shared-detail.scss',
})
export class CustomerDetailDialog {
  private readonly customerApi = inject(CustomerApi);
  private readonly opportunityApi = inject(OpportunityApi);
  private readonly router = inject(Router);

  protected readonly dialogRef = inject<MatDialogRef<CustomerDetailDialog>>(MatDialogRef);
  private readonly customerId = inject<string>(MAT_DIALOG_DATA);

  protected readonly interestLabel = mainInterestLabel;
  protected readonly phoneMask = phoneMask;
  protected readonly opportunityLabel = opportunityStatusLabel;
  protected readonly opportunityTone = opportunityStatusTone;

  protected readonly customer = signal<Customer | null>(null);
  protected readonly opportunities = signal<Opportunity[]>([]);
  protected readonly loading = signal(true);
  protected readonly error = signal<string | null>(null);

  constructor() {
    this.customerApi.findById(this.customerId).subscribe({
      next: (customer) => {
        this.customer.set(customer);
        this.loading.set(false);
      },
      error: () => {
        this.error.set('Não foi possível carregar o cliente.');
        this.loading.set(false);
      },
    });

    this.opportunityApi.search({ customerId: this.customerId }, { size: 50 }).subscribe({
      next: (page) => this.opportunities.set(page.content),
      error: () => this.opportunities.set([]),
    });
  }

  protected edit(): void {
    this.dialogRef.close();
    void this.router.navigate(['/customers', this.customerId, 'edit']);
  }
}
