import { CurrencyPipe } from '@angular/common';
import { Component, inject, signal } from '@angular/core';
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

import { CustomerApi } from '../../core/api/customer-api';
import { OpportunityApi } from '../../core/api/opportunity-api';
import { VehicleApi } from '../../core/api/vehicle-api';
import {
  OPPORTUNITY_STATUS_OPTIONS,
  opportunityStatusLabel,
  opportunityStatusTone,
} from '../../core/labels';
import { Customer } from '../../core/models/customer';
import {
  Opportunity,
  OpportunityFilter,
  OpportunityStatus,
} from '../../core/models/opportunity';
import { Vehicle } from '../../core/models/vehicle';
import { NotificationService } from '../../core/notification.service';
import { PagedListStore } from '../../core/paged-list-store';
import { ConfirmDialog, ConfirmDialogData } from '../../shared/confirm-dialog';
import { EmptyState, ErrorState, LoadingBar } from '../../shared/list-states';
import { StatusChip } from '../../shared/status-chip';
import { OpportunityDetailDialog } from './opportunity-detail-dialog';

@Component({
  selector: 'app-opportunity-list-page',
  imports: [
    ReactiveFormsModule,
    RouterLink,
    CurrencyPipe,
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
  templateUrl: './opportunity-list-page.html',
  styleUrl: '../shared-list.scss',
})
export class OpportunityListPage {
  private readonly api = inject(OpportunityApi);
  private readonly customerApi = inject(CustomerApi);
  private readonly vehicleApi = inject(VehicleApi);
  private readonly dialog = inject(MatDialog);
  private readonly router = inject(Router);
  private readonly notifications = inject(NotificationService);
  private readonly formBuilder = inject(FormBuilder);

  protected readonly statusOptions = OPPORTUNITY_STATUS_OPTIONS;
  protected readonly statusLabel = opportunityStatusLabel;
  protected readonly statusTone = opportunityStatusTone;

  protected readonly columns = ['customer', 'vehicle', 'proposedValue', 'status', 'actions'];

  /** Opções dos filtros por cliente e por veículo, carregadas uma vez na abertura da tela. */
  protected readonly customers = signal<Customer[]>([]);
  protected readonly vehicles = signal<Vehicle[]>([]);

  protected readonly filterForm = this.formBuilder.group({
    q: [''],
    status: [null as string | null],
    customerId: [null as string | null],
    vehicleId: [null as string | null],
  });

  protected readonly store = new PagedListStore<Opportunity, OpportunityFilter>((filter, page) =>
    this.api.search(filter, page),
  );

  constructor() {
    this.store.load();
    // Listas de apoio dos filtros. Falha aqui não impede usar a tela: os selects ficam vazios e o
    // resto dos filtros continua funcionando.
    this.customerApi.search({}, { size: 200, sort: 'name,asc' }).subscribe({
      next: (page) => this.customers.set(page.content),
      error: () => this.customers.set([]),
    });
    this.vehicleApi.search({}, { size: 200, sort: 'brand,asc' }).subscribe({
      next: (page) => this.vehicles.set(page.content),
      error: () => this.vehicles.set([]),
    });
  }

  protected applyFilter(): void {
    this.store.applyFilter(this.filterForm.value as OpportunityFilter);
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

  protected openDetail(opportunity: Opportunity): void {
    this.dialog.open(OpportunityDetailDialog, {
      data: opportunity.id,
      width: '580px',
      maxWidth: '95vw',
      autoFocus: 'dialog',
    });
  }

  protected edit(opportunity: Opportunity): void {
    void this.router.navigate(['/opportunities', opportunity.id, 'edit']);
  }

  /**
   * Move a negociação no funil direto pela lista.
   *
   * Recarrega tudo depois de salvar porque a mudança tem efeito colateral: vender um veículo
   * também encerra as demais oportunidades dele (P-04). Atualizar só a linha alterada deixaria a
   * tela mostrando estados que o servidor já mudou.
   */
  protected changeStatus(opportunity: Opportunity, status: OpportunityStatus): void {
    if (opportunity.status === status) {
      return;
    }
    this.api.changeStatus(opportunity.id, status).subscribe({
      next: () => {
        this.notifications.success(`Estágio alterado para "${opportunityStatusLabel(status)}".`);
        this.store.load();
      },
      error: (error: unknown) => this.notifications.apiError(error),
    });
  }

  protected remove(opportunity: Opportunity): void {
    const data: ConfirmDialogData = {
      title: 'Excluir oportunidade',
      message:
        `Excluir a negociação de "${opportunity.customer.name}" ` +
        `para ${opportunity.vehicle.brand} ${opportunity.vehicle.model}?`,
      confirmLabel: 'Excluir',
      destructive: true,
    };

    this.dialog
      .open(ConfirmDialog, { data, width: '440px', maxWidth: '95vw' })
      .afterClosed()
      .subscribe((confirmed) => {
        if (!confirmed) {
          return;
        }
        this.api.delete(opportunity.id).subscribe({
          next: () => {
            this.notifications.success('Oportunidade excluída.');
            this.store.load();
          },
          error: (error: unknown) => this.notifications.apiError(error),
        });
      });
  }
}
