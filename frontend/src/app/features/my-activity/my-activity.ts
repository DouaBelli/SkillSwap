import { Component, signal, inject, OnInit } from '@angular/core';
import { NgClass } from '@angular/common';
import { RouterLink } from '@angular/router';
import { Observable, forkJoin } from 'rxjs';
import { errorMessage } from '../../core/api';
import {
  ActionResult,
  RequestService,
  RequestView,
} from '../../core/services/request/request.service';
import { ReportDialog } from '../../shared/report-dialog/report-dialog';

/** The longest reject or cancel reason the server accepts. */
export const MAX_REASON = 500;

interface ActivityRequest {
  requestId: number;
  offerTitle: string;
  /** The other person of the request: the volunteer in Sent, the requester in Received. */
  otherId: number;
  otherName: string;
  message: string;
  status: string;
  performedAt: string | null;
  role: 'REQUESTER' | 'VOLUNTEER';
  actions: string[];
  rejectReason: string | null;
  cancelReason: string | null;
  /** Only filled for the student who gave it; volunteers never see single ratings (NFR-7). */
  rating: number | null;
}

/** Checks a reject or cancel reason. Returns the error to show, or '' when it is fine. */
export function reasonError(reason: string, required: boolean): string {
  const text = reason.trim();
  if (required && !text) {
    return 'Please give a reason for cancelling.';
  }
  if (text.length > MAX_REASON) {
    return `The reason can be at most ${MAX_REASON} characters.`;
  }
  return '';
}

/** The rating is optional (0 = none) or a whole number from 1 to 5. */
export function ratingError(rating: number): string {
  if (rating === 0) return '';
  return Number.isInteger(rating) && rating >= 1 && rating <= 5
    ? ''
    : 'The rating must be from 1 to 5 stars.';
}

/**
 * My activity: the requests the user sent and received, with the buttons of the volunteering flow.
 * The app has no zone.js, so everything the screen shows is a signal: setting it redraws the page.
 */
@Component({
  selector: 'app-my-activity',
  imports: [NgClass, RouterLink, ReportDialog],
  templateUrl: './my-activity.html',
  styleUrl: './my-activity.css',
})
export class MyActivity implements OnInit {
  private readonly requestService = inject(RequestService);

  readonly maxReason = MAX_REASON;
  readonly stars = [1, 2, 3, 4, 5];

  activeTab = signal<'sent' | 'received'>('sent');

  sentRequests = signal<ActivityRequest[]>([]);
  receivedRequests = signal<ActivityRequest[]>([]);
  loading = signal(false);
  errorMessage = signal('');
  successMessage = signal('');

  /** The request whose button was pressed; its buttons are disabled until the server answers. */
  busyId = signal<number | null>(null);

  // Pop-ups
  showCancelDialog = signal(false);
  showRejectDialog = signal(false);
  showConfirmDialog = signal(false);
  selectedRequest = signal<ActivityRequest | null>(null);
  cancelReason = signal('');
  rejectReason = signal('');
  rating = signal(0);
  submitting = signal(false);
  /** Error shown inside the open pop-up (instead of alert()). */
  dialogError = signal('');

  // Report pop-up (report the other person, or "Report no confirmation")
  reportTarget = signal<{ requestId: number; noConfirmation: boolean; heading: string } | null>(null);

  ngOnInit(): void {
    this.loadRequests();
  }

  loadRequests(): void {
    this.loading.set(true);
    this.errorMessage.set('');

    forkJoin({
      sent: this.requestService.getSentRequests(),
      received: this.requestService.getReceivedRequests(),
    }).subscribe({
      next: ({ sent, received }) => {
        this.sentRequests.set(sent.map((r) => this.mapRequest(r)));
        this.receivedRequests.set(received.map((r) => this.mapRequest(r)));
        this.loading.set(false);
      },
      error: (error: unknown) => {
        this.errorMessage.set(errorMessage(error, 'Could not load your requests.'));
        this.loading.set(false);
      },
    });
  }

  private mapRequest(request: RequestView): ActivityRequest {
    const iAmRequester = request.role === 'REQUESTER';
    return {
      requestId: request.requestId,
      offerTitle: request.offerTitle,
      otherId: iAmRequester ? request.volunteerId : request.requesterId,
      otherName: iAmRequester ? request.volunteerName : request.requesterName,
      message: request.message ?? '',
      status: request.status,
      performedAt: request.performedAt ?? null,
      role: request.role as 'REQUESTER' | 'VOLUNTEER',
      actions: request.actions ?? [],
      rejectReason: request.rejectReason ?? null,
      cancelReason: request.cancelReason ?? null,
      rating: request.rating ?? null,
    };
  }

  switchTab(tab: 'sent' | 'received'): void {
    this.activeTab.set(tab);
  }

  actionLabel(action: string): string {
    const labels: Record<string, string> = {
      ACCEPT: 'Accept',
      REJECT: 'Reject',
      PERFORM: 'Service Performed',
      CONFIRM: 'Confirm',
      CANCEL: 'Cancel',
    };

    return labels[action] ?? action;
  }

  actionClass(action: string): string {
    return action.toLowerCase();
  }

  starsText(rating: number): string {
    return '★'.repeat(rating) + '☆'.repeat(5 - rating);
  }

  handleAction(request: ActivityRequest, action: string): void {
    this.dialogError.set('');

    if (action === 'CANCEL') {
      this.selectedRequest.set(request);
      this.cancelReason.set('');
      this.showCancelDialog.set(true);
      return;
    }

    if (action === 'REJECT') {
      this.selectedRequest.set(request);
      this.rejectReason.set('');
      this.showRejectDialog.set(true);
      return;
    }

    if (action === 'CONFIRM') {
      this.selectedRequest.set(request);
      this.rating.set(0);
      this.showConfirmDialog.set(true);
      return;
    }

    let operation: Observable<ActionResult>;
    switch (action) {
      case 'ACCEPT':
        operation = this.requestService.acceptRequest(request.requestId);
        break;
      case 'PERFORM':
        operation = this.requestService.performRequest(request.requestId);
        break;
      default:
        return;
    }

    if (this.busyId() !== null) {
      return;
    }
    this.busyId.set(request.requestId);
    this.errorMessage.set('');
    this.successMessage.set('');

    operation.subscribe({
      next: (response: ActionResult) => {
        this.busyId.set(null);
        this.applyResult(response);
      },
      error: (error: unknown) => {
        this.busyId.set(null);
        this.errorMessage.set(
          errorMessage(error, `Could not ${this.actionLabel(action).toLowerCase()} the request.`),
        );
      },
    });
  }

  /** Puts the new state of the request in its list and shows the server's success message. */
  private applyResult(response: ActionResult): void {
    const updated = this.mapRequest(response.request);
    const replace = (list: ActivityRequest[]) =>
      list.map((r) => (r.requestId === updated.requestId ? updated : r));
    this.sentRequests.update(replace);
    this.receivedRequests.update(replace);
    this.errorMessage.set('');
    this.successMessage.set(response.message);
  }

  // ----- Report -----
  /** The volunteer can report a missing confirmation 7 days after "Service performed". */
  canReportNoConfirmation(request: ActivityRequest): boolean {
    if (request.role !== 'VOLUNTEER' || request.status !== 'PERFORMED' || !request.performedAt) {
      return false;
    }
    return Date.now() - Date.parse(request.performedAt) >= 7 * 24 * 60 * 60 * 1000;
  }

  openReport(request: ActivityRequest, noConfirmation: boolean): void {
    this.reportTarget.set({
      requestId: request.requestId,
      noConfirmation,
      heading: noConfirmation ? 'Report no confirmation' : 'Report this request',
    });
  }

  onReported(message: string): void {
    this.reportTarget.set(null);
    this.errorMessage.set('');
    this.successMessage.set(message);
  }

  // ----- Reject -----
  rejectError(): string {
    return reasonError(this.rejectReason(), false);
  }

  closeRejectDialog(): void {
    this.showRejectDialog.set(false);
    this.selectedRequest.set(null);
    this.rejectReason.set('');
    this.dialogError.set('');
  }

  submitReject(): void {
    const request = this.selectedRequest();
    if (!request || this.submitting()) {
      return;
    }
    const problem = this.rejectError();
    if (problem) {
      this.dialogError.set(problem);
      return;
    }

    this.submitting.set(true);
    this.dialogError.set('');
    const reason = this.rejectReason().trim();

    this.requestService.rejectRequest(request.requestId, reason ? { reason } : {}).subscribe({
      next: (response: ActionResult) => {
        this.submitting.set(false);
        this.closeRejectDialog();
        this.applyResult(response);
      },
      error: (error: unknown) => {
        this.submitting.set(false);
        this.dialogError.set(errorMessage(error, 'Could not reject the request.'));
      },
    });
  }

  // ----- Confirm -----
  closeConfirmDialog(): void {
    this.showConfirmDialog.set(false);
    this.selectedRequest.set(null);
    this.rating.set(0);
    this.dialogError.set('');
  }

  /** Clicking the chosen star again removes the rating, because it is optional. */
  setRating(value: number): void {
    this.rating.set(this.rating() === value ? 0 : value);
    this.dialogError.set('');
  }

  submitConfirm(): void {
    const request = this.selectedRequest();
    if (!request || this.submitting()) {
      return;
    }
    const problem = ratingError(this.rating());
    if (problem) {
      this.dialogError.set(problem);
      return;
    }

    this.submitting.set(true);
    this.dialogError.set('');
    const rating = this.rating();

    this.requestService
      .confirmRequest(request.requestId, rating > 0 ? { rating } : {})
      .subscribe({
        next: (response: ActionResult) => {
          this.submitting.set(false);
          this.closeConfirmDialog();
          this.applyResult(response);
        },
        error: (error: unknown) => {
          this.submitting.set(false);
          this.dialogError.set(errorMessage(error, 'Could not confirm the service.'));
        },
      });
  }

  // ----- Cancel -----
  cancelError(): string {
    return reasonError(this.cancelReason(), true);
  }

  closeCancelDialog(): void {
    this.showCancelDialog.set(false);
    this.selectedRequest.set(null);
    this.cancelReason.set('');
    this.dialogError.set('');
  }

  confirmCancel(): void {
    const request = this.selectedRequest();
    if (!request || this.submitting()) {
      return;
    }
    const problem = this.cancelError();
    if (problem) {
      this.dialogError.set(problem);
      return;
    }

    this.submitting.set(true);
    this.dialogError.set('');

    this.requestService
      .cancelRequest(request.requestId, { reason: this.cancelReason().trim() })
      .subscribe({
        next: (response: ActionResult) => {
          this.submitting.set(false);
          this.closeCancelDialog();
          this.applyResult(response);
        },
        error: (error: unknown) => {
          this.submitting.set(false);
          this.dialogError.set(errorMessage(error, 'Could not cancel the request.'));
        },
      });
  }
}
