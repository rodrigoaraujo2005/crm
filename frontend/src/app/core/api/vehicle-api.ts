import { HttpClient } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { Observable } from 'rxjs';

import { Page, PageQuery } from '../models/page';
import { Vehicle, VehicleFilter, VehicleRequest } from '../models/vehicle';
import { toHttpParams } from './http-params';

@Injectable({ providedIn: 'root' })
export class VehicleApi {
  private readonly http = inject(HttpClient);
  private readonly baseUrl = '/api/v1/vehicles';

  search(filter: VehicleFilter, page: PageQuery): Observable<Page<Vehicle>> {
    return this.http.get<Page<Vehicle>>(this.baseUrl, {
      params: toHttpParams({ ...filter, ...page }),
    });
  }

  findById(id: string): Observable<Vehicle> {
    return this.http.get<Vehicle>(`${this.baseUrl}/${id}`);
  }

  create(request: VehicleRequest): Observable<Vehicle> {
    return this.http.post<Vehicle>(this.baseUrl, request);
  }

  update(id: string, request: VehicleRequest): Observable<Vehicle> {
    return this.http.put<Vehicle>(`${this.baseUrl}/${id}`, request);
  }

  delete(id: string): Observable<void> {
    return this.http.delete<void>(`${this.baseUrl}/${id}`);
  }
}
