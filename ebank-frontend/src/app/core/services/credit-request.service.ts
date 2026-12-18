import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { environment } from '../../../environments/environment';
import {
  CreateCreditRequest, CreditDashboard, CreditDecision, CreditRequest
} from '../../shared/models/credit-request.model';

/** Appels au credit-service via la Gateway. */
@Injectable({ providedIn: 'root' })
export class CreditRequestService {

  private readonly http = inject(HttpClient);
  private readonly baseUrl = `${environment.gatewayUrl}/credit-requests`;

  create(request: CreateCreditRequest): Observable<CreditRequest> {
    return this.http.post<CreditRequest>(this.baseUrl, request);
  }

  myRequests(): Observable<CreditRequest[]> {
    return this.http.get<CreditRequest[]>(`${this.baseUrl}/me`);
  }

  byPeriod(startDate?: string, endDate?: string): Observable<CreditRequest[]> {
    return this.http.get<CreditRequest[]>(`${this.baseUrl}/period`, { params: periodParams(startDate, endDate) });
  }

  dashboard(startDate?: string, endDate?: string): Observable<CreditDashboard> {
    return this.http.get<CreditDashboard>(`${this.baseUrl}/dashboard`, { params: periodParams(startDate, endDate) });
  }

  decide(reference: string, decision: CreditDecision): Observable<CreditRequest> {
    return this.http.patch<CreditRequest>(`${this.baseUrl}/${reference}/decision`, decision);
  }
}

/** Les dates du filtre (AAAA-MM-JJ) deviennent une période ISO couvrant les jours entiers. */
function periodParams(startDate?: string, endDate?: string): HttpParams {
  let params = new HttpParams();
  if (startDate) {
    params = params.set('startDate', `${startDate}T00:00:00`);
  }
  if (endDate) {
    params = params.set('endDate', `${endDate}T23:59:59`);
  }
  return params;
}
