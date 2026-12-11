import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { API_URL } from '../core/api';
import { CreditSummary } from './credit-models';

/** Every call of the My credits and certificates screen to the backend. */
@Injectable({ providedIn: 'root' })
export class CreditApi {
  private readonly http = inject(HttpClient);

  summary(): Observable<CreditSummary> {
    return this.http.get<CreditSummary>(`${API_URL}/credits/summary`);
  }

  /** The certificate PDF as a file. The login token is added by the auth interceptor. */
  certificatePdf(certificateId: number): Observable<Blob> {
    return this.http.get(`${API_URL}/certificates/${certificateId}/pdf`, { responseType: 'blob' });
  }
}
