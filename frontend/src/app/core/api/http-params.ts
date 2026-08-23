import { HttpParams } from '@angular/common/http';

/**
 * Monta os query params ignorando valores vazios.
 *
 * Enviar `?brand=` faria o backend filtrar por marca em branco em vez de não filtrar; por isso
 * `null`, `undefined` e string vazia são omitidos, e não convertidos.
 */
export function toHttpParams(source: Record<string, unknown>): HttpParams {
  let params = new HttpParams();
  for (const [key, value] of Object.entries(source)) {
    if (value === null || value === undefined || value === '') {
      continue;
    }
    params = params.set(key, String(value));
  }
  return params;
}
