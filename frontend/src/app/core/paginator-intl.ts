import { MatPaginatorIntl } from '@angular/material/paginator';

/**
 * Rótulos do paginador em pt-BR.
 *
 * O Angular Material só traz os textos em inglês; sem isto a interface fica com
 * "Items per page" e "1 – 10 of 18" no meio de telas em português.
 */
export function ptBrPaginatorIntl(): MatPaginatorIntl {
  const intl = new MatPaginatorIntl();

  intl.itemsPerPageLabel = 'Itens por página:';
  intl.nextPageLabel = 'Próxima página';
  intl.previousPageLabel = 'Página anterior';
  intl.firstPageLabel = 'Primeira página';
  intl.lastPageLabel = 'Última página';

  intl.getRangeLabel = (page: number, pageSize: number, length: number): string => {
    if (length === 0 || pageSize === 0) {
      return `0 de ${length}`;
    }
    const total = Math.max(length, 0);
    const start = page * pageSize;
    // A última página costuma ser parcial: o fim é o total, não start + pageSize.
    const end = start < total ? Math.min(start + pageSize, total) : start + pageSize;
    return `${start + 1} – ${end} de ${total}`;
  };

  return intl;
}
