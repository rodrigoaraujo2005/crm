import { Component, inject } from '@angular/core';
import { FormBuilder, ReactiveFormsModule } from '@angular/forms';
import { MatButtonModule } from '@angular/material/button';
import { MatDialog } from '@angular/material/dialog';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatIconModule } from '@angular/material/icon';
import { MatInputModule } from '@angular/material/input';
import { MatMenuModule } from '@angular/material/menu';
import { MatPaginatorModule, PageEvent } from '@angular/material/paginator';
import { MatSelectModule } from '@angular/material/select';
import { MatSortModule, Sort } from '@angular/material/sort';
import { MatTableModule } from '@angular/material/table';
import { Router, RouterLink } from '@angular/router';

import { CustomerApi } from '../../core/api/customer-api';
import { MAIN_INTEREST_OPTIONS, mainInterestLabel, phoneMask } from '../../core/labels';
import { Customer, CustomerFilter } from '../../core/models/customer';
import { NotificationService } from '../../core/notification.service';
import { PagedListStore } from '../../core/paged-list-store';
import { ConfirmDialog, ConfirmDialogData } from '../../shared/confirm-dialog';
import { EmptyState, ErrorState, LoadingBar } from '../../shared/list-states';
import { CustomerDetailDialog } from './customer-detail-dialog';

@Component({
  selector: 'app-customer-list-page',
  imports: [
    ReactiveFormsModule,
    RouterLink,
    MatTableModule,
    MatSortModule,
    MatPaginatorModule,
    MatFormFieldModule,
    MatInputModule,
    MatSelectModule,
    MatButtonModule,
    MatIconModule,
    MatMenuModule,
    LoadingBar,
    EmptyState,
    ErrorState,
  ],
  templateUrl: './customer-list-page.html',
  styleUrl: '../shared-list.scss',
})
export class CustomerListPage {
  private readonly api = inject(CustomerApi);
  private readonly dialog = inject(MatDialog);
  private readonly router = inject(Router);
  private readonly notifications = inject(NotificationService);
  private readonly formBuilder = inject(FormBuilder);

  protected readonly interestOptions = MAIN_INTEREST_OPTIONS;
  protected readonly interestLabel = mainInterestLabel;
  protected readonly phoneMask = phoneMask;

  protected readonly columns = ['name', 'email', 'phone', 'mainInterest', 'actions'];

  protected readonly filterForm = this.formBuilder.group({
    q: [''],
    mainInterest: [null as string | null],
  });

  protected readonly store = new PagedListStore<Customer, CustomerFilter>((filter, page) =>
    this.api.search(filter, page),
  );

  constructor() {
    this.store.load();
  }

  protected applyFilter(): void {
    this.store.applyFilter(this.filterForm.value as CustomerFilter);
  }

  protected clearFilter(): void {
    this.filterForm.reset();
    this.store.clearFilter();
  }

  protected onPage(event: PageEvent): void {
    this.store.changePage(event.pageIndex, event.pageSize);
  }

  protected onSort(sort: Sort): void {
    this.store.changeSort(sort.active, sort.direction);
  }

  protected openDetail(customer: Customer): void {
    this.dialog.open(CustomerDetailDialog, {
      data: customer.id,
      width: '560px',
      maxWidth: '95vw',
      autoFocus: 'dialog',
    });
  }

  protected edit(customer: Customer): void {
    void this.router.navigate(['/customers', customer.id, 'edit']);
  }

  protected remove(customer: Customer): void {
    const data: ConfirmDialogData = {
      title: 'Excluir cliente',
      message: `Excluir "${customer.name}"? Esta ação não pode ser desfeita.`,
      confirmLabel: 'Excluir',
      destructive: true,
    };

    this.dialog
      .open(ConfirmDialog, { data, width: '420px', maxWidth: '95vw' })
      .afterClosed()
      .subscribe((confirmed) => {
        if (!confirmed) {
          return;
        }
        this.api.delete(customer.id).subscribe({
          next: () => {
            this.notifications.success('Cliente excluído.');
            this.store.load();
          },
          // 409 = regra P-07: o cliente tem oportunidades vinculadas.
          error: (error: unknown) => this.notifications.apiError(error),
        });
      });
  }
}
