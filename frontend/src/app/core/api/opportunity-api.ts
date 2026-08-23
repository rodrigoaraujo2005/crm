import { HttpClient } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { Observable } from 'rxjs';

import {
  Opportunity,
  OpportunityFilter,
  OpportunityRequest,
  OpportunityStatus,
} from '../models/opportunity';
import { Page, PageQuery } from '../models/page';
import { toHttpParams } from './http-params';

@Injectable({ providedIn: 'root' })
export class OpportunityApi {
  private readonly http = inject(HttpClient);
  private readonly baseUrl = '/api/v1/opportunities';

  search(filter: OpportunityFilter, page: PageQuery): Observable<Page<Opportunity>> {
    return this.http.get<Page<Opportunity>>(this.baseUrl, {
      params: toHttpParams({ ...filter, ...page }),
    });
  }

  findById(id: string): Observable<Opportunity> {
    return this.http.get<Opportunity>(`${this.baseUrl}/${id}`);
  }

  create(request: OpportunityRequest): Observable<Opportunity> {
    return this.http.post<Opportunity>(this.baseUrl, request);
  }

  update(id: string, request: OpportunityRequest): Observable<Opportunity> {
    return this.http.put<Opportunity>(`${this.baseUrl}/${id}`, request);
  }

  /**
   * Move a oportunidade no funil sem reenviar o cadastro inteiro. É o que a listagem usa ao trocar
   * o estágio direto na linha.
   */
  changeStatus(id: string, status: OpportunityStatus): Observable<Opportunity> {
    return this.http.patch<Opportunity>(`${this.baseUrl}/${id}/status`, { status });
  }

  delete(id: string): Observable<void> {
    return this.http.delete<void>(`${this.baseUrl}/${id}`);
  }
}
