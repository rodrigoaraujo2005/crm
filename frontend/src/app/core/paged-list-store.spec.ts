import { of, throwError } from 'rxjs';

import { ApiError } from './http/api-error';
import { Page, PageQuery } from './models/page';
import { PagedListStore } from './paged-list-store';

interface Row {
  id: string;
}
interface Filter {
  q?: string | null;
}

function pageOf(rows: Row[], total = rows.length, totalPages = 1): Page<Row> {
  return {
    content: rows,
    page: 0,
    size: 10,
    totalElements: total,
    totalPages,
    first: true,
    last: true,
  };
}

describe('PagedListStore', () => {
  it('carrega os itens e o total', () => {
    const store = new PagedListStore<Row, Filter>(() => of(pageOf([{ id: 'a' }, { id: 'b' }])));
    store.load();

    expect(store.items().length).toBe(2);
    expect(store.totalElements()).toBe(2);
    expect(store.loading()).toBe(false);
    expect(store.isEmpty()).toBe(false);
  });

  it('volta para a primeira página ao trocar o filtro', () => {
    // Sem isso o usuário filtra estando na página 4 e vê uma lista vazia sem entender por quê.
    const queries: PageQuery[] = [];
    const store = new PagedListStore<Row, Filter>((_filter, page) => {
      queries.push(page);
      return of(pageOf([{ id: 'a' }]));
    });

    store.changePage(3, 10);
    store.applyFilter({ q: 'corolla' });

    expect(store.pageIndex()).toBe(0);
    expect(queries.at(-1)?.page).toBe(0);
  });

  it('repassa filtro, paginação e ordenação para o carregador', () => {
    let received: { filter: Filter; page: PageQuery } | null = null;
    const store = new PagedListStore<Row, Filter>((filter, page) => {
      received = { filter, page };
      return of(pageOf([]));
    });

    store.changeSort('price', 'asc');
    store.applyFilter({ q: 'civic' });

    expect(received!.filter).toEqual({ q: 'civic' });
    expect(received!.page.sort).toBe('price,asc');
  });

  it('volta à ordenação padrão quando a direção é limpa', () => {
    const store = new PagedListStore<Row, Filter>(() => of(pageOf([])));
    store.changeSort('price', 'asc');
    store.changeSort('price', '');

    expect(store.sort()).toBe('createdAt,desc');
  });

  it('distingue lista vazia de lista filtrada sem resultado', () => {
    const store = new PagedListStore<Row, Filter>(() => of(pageOf([])));

    store.load();
    expect(store.isEmpty()).toBe(true);
    expect(store.hasActiveFilter()).toBe(false);

    store.applyFilter({ q: 'inexistente' });
    expect(store.hasActiveFilter()).toBe(true);

    // Campo em branco não conta como filtro ativo.
    store.applyFilter({ q: '' });
    expect(store.hasActiveFilter()).toBe(false);
  });

  it('guarda a mensagem da API quando o carregamento falha', () => {
    const store = new PagedListStore<Row, Filter>(() =>
      throwError(() => new ApiError(500, 'Erro interno', 'Falhou feio.')),
    );
    store.load();

    expect(store.error()).toBe('Falhou feio.');
    expect(store.items()).toEqual([]);
    expect(store.loading()).toBe(false);
    // Erro não é "vazio": a tela precisa oferecer "tentar novamente", não "cadastre o primeiro".
    expect(store.isEmpty()).toBe(false);
  });

  it('recua uma página quando a atual fica vazia após uma exclusão', () => {
    let call = 0;
    const store = new PagedListStore<Row, Filter>(() => {
      call++;
      // Primeira resposta: página 2 vazia, mas ainda há 10 registros em 1 página.
      return call === 1 ? of(pageOf([], 10, 1)) : of(pageOf([{ id: 'a' }], 10, 1));
    });

    store.changePage(2, 10);

    expect(store.pageIndex()).toBe(0);
    expect(store.items().length).toBe(1);
  });
});
