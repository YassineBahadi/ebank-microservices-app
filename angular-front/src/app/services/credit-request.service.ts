
import { Injectable, inject } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { Observable } from 'rxjs';

import {
  CreditRequest,
  CreateCreditRequest,
  CreditRequestStatus
} from '../model/credit-request.model';

@Injectable({
  providedIn: 'root'
})
export class CreditRequestService {

  private readonly http = inject(HttpClient);
  private readonly apiUrl = 'http://localhost:9999/credit-requests';

  // CLIENT : créer une demande
  createRequest(request: CreateCreditRequest): Observable<CreditRequest> {
    return this.http.post<CreditRequest>(this.apiUrl, request);
  }

  // CLIENT : consulter ses demandes
  getMyRequests(): Observable<CreditRequest[]> {
    return this.http.get<CreditRequest[]>(`${this.apiUrl}/me`);
  }

  // ADVISOR : consulter toutes les demandes
  getAllRequests(): Observable<CreditRequest[]> {
    return this.http.get<CreditRequest[]>(this.apiUrl);
  }

  // ADVISOR : accepter ou rejeter une demande
  processDecision(
    reference: string,
    decision: CreditRequestStatus,
    reason?: string
  ): Observable<CreditRequest> {

    let params = new HttpParams()
      .set('decision', decision);

    if (reason?.trim()) {
      params = params.set('reason', reason.trim());
    }

    return this.http.put<CreditRequest>(
      `${this.apiUrl}/${encodeURIComponent(reference)}/decision`,
      null,
      { params }
    );
  }
}
