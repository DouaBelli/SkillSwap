/** Shapes returned by GET /api/credits/summary (same names as the backend CreditDtos). */
export interface HistoryItem {
  transactionId: number;
  requestId: number;
  offerTitle: string;
  studentName: string;
  credits: number;
  earnedAt: string;
}

export interface CertificateItem {
  certificateId: number;
  milestoneId: number;
  title: string;
  creditsRequired: number;
  issuedAt: string;
}

export interface CreditSummary {
  totalCredits: number;
  /** Credits needed for the next certificate, or null when all certificates are earned. */
  nextMilestone: number | null;
  creditsToNext: number | null;
  history: HistoryItem[];
  certificates: CertificateItem[];
}
