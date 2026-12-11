import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { API_URL } from '../core/api';

/** What is reported: an offer, a user, or a request. */
export type ReportType = 'OFFER' | 'USER' | 'REQUEST';

/** Same shape as ReportDtos.CreateReportBody in the backend. */
export interface CreateReportBody {
  type: ReportType;
  targetId: number;
  reasonCode: string;
  note?: string;
}

/** Same shape as ReportDtos.ReportResult. */
export interface ReportResult {
  message: string;
  reportId: number;
}

/** The reasons of the Report form (same codes as the backend). */
export const REPORT_REASONS: { code: string; label: string }[] = [
  { code: 'BAD_ADVICE', label: 'Bad or wrong advice' },
  { code: 'RUDE_BEHAVIOUR', label: 'Rude or disrespectful behaviour' },
  { code: 'FAKE_POINTS', label: 'Fake points or cheating' },
  { code: 'SPAM', label: 'Spam or unrelated content' },
  { code: 'OTHER', label: 'Something else' },
];

@Injectable({ providedIn: 'root' })
export class ReportApi {
  private readonly http = inject(HttpClient);

  create(body: CreateReportBody): Observable<ReportResult> {
    return this.http.post<ReportResult>(`${API_URL}/reports`, body);
  }
}
