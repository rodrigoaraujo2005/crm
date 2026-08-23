import { computed, signal } from '@angular/core';
import { Observable } from 'rxjs';

import { ApiError } from './http/api-error';
import { Page, PageQuery } from './models/page';

/**
 * Estado de uma listagem paginada com filtros.
 *
 * As três telas de listagem — veículos, clientes e oportunidades — têm exatamente a mesma mecânica:
 * carregar, paginar, ordenar, filtrar, e exibir estados de carregando/vazio/erro. Concentrar isso
 * aqui evita repetir a lógica (e os bugs sutis dela, como esquecer de voltar para a primeira página
 * ao trocar o filtro) em cada componente.
 *
 * É uma classe comum, instanciada pelo componente — não um serviço injetável — porque o estado
 * pertence à tela e deve morrer junto com ela.
 */
export class PagedListStore<T, F extends object> {
  private readonly loader: (filter: F, page: PageQuery) => Observable<Page<T>>;

  readonly items = signal<T[]>([]);
  readonly totalElements = signal(0);
  readonly pageIndex = signal(0);
  readonly pageSize = signal(10);
  readonly sort = signal<string>('createdAt,desc');
  readonly filter = signal<F>({} as F);

  readonly loading = signal(false);
  readonly error = signal<string | null>(null);

  /** Vazio de verdade: já carregou, não deu erro e não veio nada. */
  readonly isEmpty = computed(
    () => !this.loading() && this.error() === null && this.items().length === 0,
  );

  /** Distingue "nada cadastrado" de "nada encontrado para este filtro" na mensagem de vazio. */
  readonly hasActiveFilter = computed(() =>
    Object.values(this.filter() as Record<string, unknown>).some(
      (value) => value !== null && value !== undefined && value !== '',
    ),
  );

  constructor(loader: (filter: F, page: PageQuery) => Observable<Page<T>>) {
    this.loader = loader;
  }

  load(): void {
    this.loading.set(true);
    this.error.set(null);

    this.loader(this.filter(), {
      page: this.pageIndex(),
      size: this.pageSize(),
      sort: this.sort(),
    }).subscribe({
      next: (page) => {
        this.items.set(page.content);
        this.totalElements.set(page.totalElements);
        // Excluir o último item de uma página deixa o índice além do fim; recua uma página em vez
        // de mostrar uma lista vazia com paginador dizendo que há resultados.
        if (page.content.length === 0 && page.totalElements > 0 && this.pageIndex() > 0) {
          this.pageIndex.set(Math.max(0, page.totalPages - 1));
          this.load();
          return;
        }
        this.loading.set(false);
      },
      error: (error: unknown) => {
        this.items.set([]);
        this.totalElements.set(0);
        this.error.set(
          error instanceof ApiError ? error.detail : 'Não foi possível carregar os dados.',
        );
        this.loading.set(false);
      },
    });
  }

  /** Trocar o filtro sempre volta para a primeira página. */
  applyFilter(filter: F): void {
    this.filter.set(filter);
    this.pageIndex.set(0);
    this.load();
  }

  clearFilter(): void {
    this.applyFilter({} as F);
  }

  changePage(pageIndex: number, pageSize: number): void {
    this.pageIndex.set(pageIndex);
    this.pageSize.set(pageSize);
    this.load();
  }

  changeSort(active: string, direction: 'asc' | 'desc' | ''): void {
    this.sort.set(direction ? `${active},${direction}` : 'createdAt,desc');
    this.pageIndex.set(0);
    this.load();
  }
}
