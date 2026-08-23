import { CurrencyPipe, DecimalPipe } from '@angular/common';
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
import { MatTooltipModule } from '@angular/material/tooltip';
import { Router, RouterLink } from '@angular/router';

import { VehicleApi } from '../../core/api/vehicle-api';
import { VEHICLE_STATUS_OPTIONS, vehicleStatusLabel, vehicleStatusTone } from '../../core/labels';
import { Vehicle, VehicleFilter } from '../../core/models/vehicle';
import { NotificationService } from '../../core/notification.service';
import { PagedListStore } from '../../core/paged-list-store';
import { ConfirmDialog, ConfirmDialogData } from '../../shared/confirm-dialog';
import { EmptyState, ErrorState, LoadingBar } from '../../shared/list-states';
import { StatusChip } from '../../shared/status-chip';
import { VehicleDetailDialog } from './vehicle-detail-dialog';

@Component({
  selector: 'app-vehicle-list-page',
  imports: [
    ReactiveFormsModule,
    RouterLink,
    CurrencyPipe,
    DecimalPipe,
    MatTableModule,
    MatSortModule,
    MatPaginatorModule,
    MatFormFieldModule,
    MatInputModule,
    MatSelectModule,
    MatButtonModule,
    MatIconModule,
    MatMenuModule,
    MatTooltipModule,
    StatusChip,
    LoadingBar,
    EmptyState,
    ErrorState,
  ],
  templateUrl: './vehicle-list-page.html',
  styleUrl: '../shared-list.scss',
})
export class VehicleListPage {
  private readonly api = inject(VehicleApi);
  private readonly dialog = inject(MatDialog);
  private readonly router = inject(Router);
  private readonly notifications = inject(NotificationService);
  private readonly formBuilder = inject(FormBuilder);

  protected readonly statusOptions = VEHICLE_STATUS_OPTIONS;
  protected readonly statusLabel = vehicleStatusLabel;
  protected readonly statusTone = vehicleStatusTone;

  protected readonly columns = ['brand', 'modelYear', 'price', 'mileage', 'status', 'actions'];

  protected readonly filterForm = this.formBuilder.group({
    q: [''],
    status: [null as string | null],
    yearMin: [null as number | null],
    yearMax: [null as number | null],
    priceMin: [null as number | null],
    priceMax: [null as number | null],
  });

  protected readonly store = new PagedListStore<Vehicle, VehicleFilter>((filter, page) =>
    this.api.search(filter, page),
  );

  constructor() {
    this.store.load();
  }

  protected applyFilter(): void {
    this.store.applyFilter(this.filterForm.value as VehicleFilter);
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

  protected openDetail(vehicle: Vehicle): void {
    this.dialog.open(VehicleDetailDialog, {
      data: vehicle.id,
      width: '560px',
      maxWidth: '95vw',
      autoFocus: 'dialog',
    });
  }

  protected edit(vehicle: Vehicle): void {
    void this.router.navigate(['/vehicles', vehicle.id, 'edit']);
  }

  protected remove(vehicle: Vehicle): void {
    const data: ConfirmDialogData = {
      title: 'Excluir veículo',
      message: `Excluir "${vehicle.brand} ${vehicle.model}"? Esta ação não pode ser desfeita.`,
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
        this.api.delete(vehicle.id).subscribe({
          next: () => {
            this.notifications.success('Veículo excluído.');
            this.store.load();
          },
          // Um 409 aqui é a regra P-07 (veículo com oportunidades vinculadas); a mensagem da API
          // já explica o que fazer, então basta exibi-la.
          error: (error: unknown) => this.notifications.apiError(error),
        });
      });
  }
}
