import { Component, input, output } from '@angular/core';
import { MatButtonModule } from '@angular/material/button';
import { MatIconModule } from '@angular/material/icon';
import { MatProgressBarModule } from '@angular/material/progress-bar';

/** Barra de carregamento fina no topo da tabela, sem deslocar o conteúdo. */
@Component({
  selector: 'app-loading-bar',
  imports: [MatProgressBarModule],
  template: `
    @if (loading()) {
      <mat-progress-bar mode="indeterminate" />
    } @else {
      <div class="placeholder"></div>
    }
  `,
  styles: `
    .placeholder {
      height: 4px;
    }
  `,
})
export class LoadingBar {
  readonly loading = input<boolean>(false);
}

/**
 * Estado vazio de uma listagem.
 *
 * Distingue "não há nada cadastrado" de "o filtro não encontrou nada" — são situações diferentes e
 * pedem ações diferentes: cadastrar o primeiro registro, ou limpar o filtro.
 */
@Component({
  selector: 'app-empty-state',
  imports: [MatIconModule, MatButtonModule],
  template: `
    <div class="empty">
      <mat-icon>{{ filtered() ? 'search_off' : 'inbox' }}</mat-icon>
      <p class="title">{{ filtered() ? 'Nenhum resultado para este filtro' : emptyTitle() }}</p>
      <p class="hint">
        {{ filtered() ? 'Ajuste ou limpe os filtros para ver mais registros.' : emptyHint() }}
      </p>
      @if (filtered()) {
        <button matButton (click)="clearFilter.emit()">Limpar filtros</button>
      }
    </div>
  `,
  styles: `
    .empty {
      display: flex;
      flex-direction: column;
      align-items: center;
      gap: 0.5rem;
      padding: 3rem 1rem;
      text-align: center;
      color: var(--mat-sys-on-surface-variant, #5f6368);
    }
    mat-icon {
      font-size: 2.5rem;
      width: 2.5rem;
      height: 2.5rem;
      opacity: 0.6;
    }
    .title {
      margin: 0;
      font-weight: 500;
    }
    .hint {
      margin: 0;
      font-size: 0.9rem;
    }
  `,
})
export class EmptyState {
  readonly filtered = input<boolean>(false);
  readonly emptyTitle = input<string>('Nenhum registro cadastrado');
  readonly emptyHint = input<string>('Use o botão de cadastro para começar.');
  readonly clearFilter = output<void>();
}

/** Falha ao carregar, com a mensagem vinda da API e a opção de tentar de novo. */
@Component({
  selector: 'app-error-state',
  imports: [MatIconModule, MatButtonModule],
  template: `
    <div class="error">
      <mat-icon>error_outline</mat-icon>
      <p class="title">Não foi possível carregar</p>
      <p class="hint">{{ message() }}</p>
      <button matButton="filled" (click)="retry.emit()">Tentar novamente</button>
    </div>
  `,
  styles: `
    .error {
      display: flex;
      flex-direction: column;
      align-items: center;
      gap: 0.5rem;
      padding: 3rem 1rem;
      text-align: center;
    }
    mat-icon {
      font-size: 2.5rem;
      width: 2.5rem;
      height: 2.5rem;
      color: var(--mat-sys-error, #b3261e);
    }
    .title {
      margin: 0;
      font-weight: 500;
    }
    .hint {
      margin: 0 0 0.5rem;
      font-size: 0.9rem;
      color: var(--mat-sys-on-surface-variant, #5f6368);
    }
  `,
})
export class ErrorState {
  readonly message = input<string>('Erro desconhecido.');
  readonly retry = output<void>();
}
