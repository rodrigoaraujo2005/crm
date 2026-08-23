import { Component, computed, input } from '@angular/core';

export type StatusTone = 'ok' | 'warn' | 'info' | 'muted';

/**
 * Etiqueta colorida de situação.
 *
 * É um `span` estilizado em vez de um `mat-chip`: chips do Material carregam comportamento de
 * seleção e remoção que aqui não existe, e o controle direto das cores mantém a mesma escala
 * semântica nas três entidades.
 */
@Component({
  selector: 'app-status-chip',
  template: `<span class="chip" [class]="'tone-' + tone()">{{ label() }}</span>`,
  styles: `
    .chip {
      display: inline-flex;
      align-items: center;
      padding: 0.15rem 0.6rem;
      border-radius: 999px;
      font-size: 0.78rem;
      font-weight: 500;
      line-height: 1.5;
      white-space: nowrap;
      border: 1px solid transparent;
    }
    .tone-ok {
      background: color-mix(in srgb, #2e7d32 14%, transparent);
      color: #1b5e20;
      border-color: color-mix(in srgb, #2e7d32 35%, transparent);
    }
    .tone-warn {
      background: color-mix(in srgb, #ef6c00 16%, transparent);
      color: #a34d00;
      border-color: color-mix(in srgb, #ef6c00 38%, transparent);
    }
    .tone-info {
      background: color-mix(in srgb, #1565c0 14%, transparent);
      color: #0d47a1;
      border-color: color-mix(in srgb, #1565c0 35%, transparent);
    }
    .tone-muted {
      background: color-mix(in srgb, #616161 14%, transparent);
      color: #424242;
      border-color: color-mix(in srgb, #616161 32%, transparent);
    }

    /* Em tema escuro as cores sólidas ficariam ilegíveis sobre fundo escuro. */
    @media (prefers-color-scheme: dark) {
      .tone-ok {
        color: #a5d6a7;
      }
      .tone-warn {
        color: #ffcc80;
      }
      .tone-info {
        color: #90caf9;
      }
      .tone-muted {
        color: #bdbdbd;
      }
    }
  `,
})
export class StatusChip {
  readonly label = input.required<string>();
  readonly tone = input<StatusTone>('muted');
}
