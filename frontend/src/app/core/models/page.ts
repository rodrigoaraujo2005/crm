/** Envelope de paginação devolvido por toda consulta de coleção da API. */
export interface Page<T> {
  content: T[];
  page: number;
  size: number;
  totalElements: number;
  totalPages: number;
  first: boolean;
  last: boolean;
}

/** Parâmetros de paginação e ordenação aceitos pela API. */
export interface PageQuery {
  page?: number;
  size?: number;
  /** Formato do Spring Data: `campo,asc` ou `campo,desc`. */
  sort?: string;
}

export const EMPTY_PAGE: Page<never> = {
  content: [],
  page: 0,
  size: 20,
  totalElements: 0,
  totalPages: 0,
  first: true,
  last: true,
};
