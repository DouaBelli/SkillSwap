import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { API_URL } from '../core/api';
import { BlockView, ReportAction, ReportView, ResolveResult, UnblockResult } from './admin-models';

/** Every call of the Admin reports screen to the backend. */
@Injectable({ providedIn: 'root' })
export class AdminApi {
  private readonly http = inject(HttpClient);

  reports(status: 'OPEN' | 'RESOLVED'): Observable<ReportView[]> {
    return this.http.get<ReportView[]>(`${API_URL}/admin/reports`, {
      params: new HttpParams().set('status', status),
    });
  }

  resolve(reportId: number, action: ReportAction, note: string): Observable<ResolveResult> {
    return this.http.post<ResolveResult>(`${API_URL}/admin/reports/${reportId}/resolve`, {
      action,
      note,
    });
  }

  blocks(): Observable<BlockView[]> {
    return this.http.get<BlockView[]>(`${API_URL}/admin/blocks`);
  }

  unblock(blockId: number, reason: string): Observable<UnblockResult> {
    return this.http.post<UnblockResult>(`${API_URL}/admin/blocks/${blockId}/unblock`, { reason });
  }
}
