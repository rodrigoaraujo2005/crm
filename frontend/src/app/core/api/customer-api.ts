import { HttpClient } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { Observable } from 'rxjs';

import { Customer, CustomerFilter, CustomerRequest } from '../models/customer';
import { Page, PageQuery } from '../models/page';
import { toHttpParams } from './http-params';

@Injectable({ providedIn: 'root' })
export class CustomerApi {
  private readonly http = inject(HttpClient);
  private readonly baseUrl = '/api/v1/customers';

  search(filter: CustomerFilter, page: PageQuery): Observable<Page<Customer>> {
    return this.http.get<Page<Customer>>(this.baseUrl, {
      params: toHttpParams({ ...filter, ...page }),
    });
  }

  findById(id: string): Observable<Customer> {
    return this.http.get<Customer>(`${this.baseUrl}/${id}`);
  }

  create(request: CustomerRequest): Observable<Customer> {
    return this.http.post<Customer>(this.baseUrl, request);
  }

  update(id: string, request: CustomerRequest): Observable<Customer> {
    return this.http.put<Customer>(`${this.baseUrl}/${id}`, request);
  }

  delete(id: string): Observable<void> {
    return this.http.delete<void>(`${this.baseUrl}/${id}`);
  }
}
