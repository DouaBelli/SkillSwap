import { Component, signal, inject, OnInit } from '@angular/core';
import { NgClass } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { HttpErrorResponse } from '@angular/common/http';
import { Observable } from 'rxjs';
import {
  ActionResult,
  RequestService,
  RequestView,
} from '../../core/services/request/request.service';
import { ReportDialog } from '../../shared/report-dialog/report-dialog';

interface ActivityRequest {
  requestId: number;
  offerTitle: string;
  studentName: string;
  message: string;
  status: string;
  performedAt: string | null;
  role: 'REQUESTER' | 'VOLUNTEER';
  actions: string[];
}

@Component({
  selector: 'app-my-activity',
  imports: [NgClass, FormsModule, ReportDialog],
  templateUrl: './my-activity.html',
  styleUrl: './my-activity.css',
})
export class MyActivity implements OnInit {
  private readonly requestService = inject(RequestService);

  activeTab = signal<'sent' | 'received'>('sent');

  showCancelDialog = signal(false);
  showRejectDialog = signal(false);
  showConfirmDialog = signal(false);
  selectedRequest: ActivityRequest | null = null;
  cancelReason = '';
  rejectReason = '';
  rating = 0;
  submitting = false;
  readonly stars = [1, 2, 3, 4, 5];

  // Report pop-up (report the other person, or "Report no confirmation")
  reportTarget = signal<{ requestId: number; noConfirmation: boolean; heading: string } | null>(null);
  reportNotice = '';

  sentRequests: ActivityRequest[] = [];
  receivedRequests: ActivityRequest[] = [];

  loading = false;
  errorMessage = '';

  ngOnInit(): void {
    this.loadRequests();
  }

  loadRequests(): void {
    this.loading = true;
    this.errorMessage = '';

    this.requestService.getSentRequests().subscribe({
      next: (requests: RequestView[]) => {
        this.sentRequests = requests.map((request) => this.mapRequest(request));

        this.requestService.getReceivedRequests().subscribe({
          next: (received: RequestView[]) => {
            this.receivedRequests = received.map((request) => this.mapRequest(request));
            this.loading = false;
          },
          error: (error: HttpErrorResponse) => {
            console.error('Received requests error:', error);
            this.errorMessage = error.error?.message ?? 'Could not load received requests.';
            this.loading = false;
          },
        });
      },
      error: (error: HttpErrorResponse) => {
        console.error('Sent requests error:', error);
        this.errorMessage = error.error?.message ?? 'Could not load sent requests.';
        this.loading = false;
      },
    });
  }

  private mapRequest(request: RequestView): ActivityRequest {
    return {
      requestId: request.requestId,
      offerTitle: request.offerTitle,
      studentName: request.role === 'REQUESTER' ? request.volunteerName : request.requesterName,
      message: request.message ?? '',
      status: request.status,
      performedAt: request.performedAt ?? null,
      role: request.role as 'REQUESTER' | 'VOLUNTEER',
      actions: request.actions ?? [],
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

  handleAction(request: ActivityRequest, action: string): void {
    if (action === 'CANCEL') {
      this.selectedRequest = request;
      this.cancelReason = '';
      this.showCancelDialog.set(true);
      return;
    }

    if (action === 'REJECT') {
      this.selectedRequest = request;
      this.rejectReason = '';
      this.showRejectDialog.set(true);
      return;
    }

    if (action === 'CONFIRM') {
      this.selectedRequest = request;
      this.rating = 0;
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

    operation.subscribe({
      next: (response: ActionResult) => {
        this.updateRequest(request, response.request);
      },
      error: (error: HttpErrorResponse) => {
        console.error(`Could not perform ${action}:`, error);
        alert(
          error.error?.message ??
            `Could not ${action.toLowerCase()} request (error ${error.status}).`,
        );
      },
    });
  }

  private updateRequest(request: ActivityRequest, updatedRequest: RequestView): void {
    Object.assign(request, this.mapRequest(updatedRequest));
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
    this.reportNotice = '';
    this.reportTarget.set({
      requestId: request.requestId,
      noConfirmation,
      heading: noConfirmation ? 'Report no confirmation' : 'Report this request',
    });
  }

  onReported(message: string): void {
    this.reportTarget.set(null);
    this.reportNotice = message;
  }

  // ----- Reject -----
  closeRejectDialog(): void {
    this.showRejectDialog.set(false);
    this.selectedRequest = null;
    this.rejectReason = '';
  }

  submitReject(): void {
    if (!this.selectedRequest || this.submitting) {
      return;
    }

    this.submitting = true;
    const request = this.selectedRequest;
    const reason = this.rejectReason.trim();

    this.requestService
      .rejectRequest(request.requestId, reason ? { reason } : {})
      .subscribe({
        next: (response: ActionResult) => {
          this.submitting = false;
          this.updateRequest(request, response.request);
          this.closeRejectDialog();
        },
        error: (error: HttpErrorResponse) => {
          this.submitting = false;
          console.error('Reject request error:', error);
          alert(error.error?.message ?? 'Could not reject request.');
        },
      });
  }

  // ----- Confirm -----
  closeConfirmDialog(): void {
    this.showConfirmDialog.set(false);
    this.selectedRequest = null;
    this.rating = 0;
  }

  setRating(value: number): void {
    this.rating = this.rating === value ? 0 : value;
  }

  submitConfirm(): void {
    if (!this.selectedRequest || this.submitting) {
      return;
    }

    this.submitting = true;
    const request = this.selectedRequest;

    this.requestService
      .confirmRequest(request.requestId, this.rating > 0 ? { rating: this.rating } : {})
      .subscribe({
        next: (response: ActionResult) => {
          this.submitting = false;
          this.updateRequest(request, response.request);
          this.closeConfirmDialog();
        },
        error: (error: HttpErrorResponse) => {
          this.submitting = false;
          console.error('Confirm request error:', error);
          alert(error.error?.message ?? 'Could not confirm request.');
        },
      });
  }

  // ----- Cancel -----
  closeCancelDialog(): void {
    this.showCancelDialog.set(false);
    this.selectedRequest = null;
    this.cancelReason = '';
  }

  confirmCancel(): void {
    if (!this.cancelReason.trim() || !this.selectedRequest || this.submitting) {
      return;
    }

    this.submitting = true;
    const request = this.selectedRequest;

    this.requestService
      .cancelRequest(request.requestId, { reason: this.cancelReason.trim() })
      .subscribe({
        next: (response: ActionResult) => {
          this.submitting = false;
          this.updateRequest(request, response.request);
          this.closeCancelDialog();
        },
        error: (error: HttpErrorResponse) => {
          this.submitting = false;
          console.error('Cancel request error:', error);
          alert(error.error?.message ?? 'Could not cancel request.');
        },
      });
  }
}