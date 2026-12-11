/** Shapes returned by the administrator API (same names as the backend AdminDtos). */
export type ReportAction = 'DISMISSED' | 'OFFER_HIDDEN' | 'USER_BLOCKED';

export interface ReportView {
  reportId: number;
  reasonCode: string;
  note: string | null;
  status: 'OPEN' | 'RESOLVED';
  createdAt: string;
  reporterId: number;
  reporterName: string;
  reportedUserId: number;
  reportedUserName: string;
  reportedBlocked: boolean;
  targetType: 'OFFER' | 'REQUEST' | 'USER';
  offerId: number | null;
  offerTitle: string | null;
  offerStatus: string | null;
  requestId: number | null;
  requestOfferTitle: string | null;
  resolutionAction: ReportAction | null;
  adminNote: string | null;
  reviewedAt: string | null;
  reviewedByName: string | null;
}

export interface BlockView {
  blockId: number;
  userId: number;
  userName: string;
  reason: string;
  reportId: number | null;
  blockedAt: string;
  blockedByName: string;
}

export interface ResolveResult {
  message: string;
  report: ReportView;
}

export interface UnblockResult {
  message: string;
}
