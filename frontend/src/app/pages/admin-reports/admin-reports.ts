import { DatePipe } from '@angular/common';
import { Component, computed, inject, signal } from '@angular/core';
import { errorMessage } from '../../core/api';
import { AdminApi } from '../../admin/admin-api';
import { BlockView, ReportAction, ReportView } from '../../admin/admin-models';

type Tab = 'open' | 'resolved' | 'blocked';

/** Admin reports: review open reports, see decisions made, and reverse blocks. */
@Component({
  selector: 'app-admin-reports',
  imports: [DatePipe],
  templateUrl: './admin-reports.html',
  styleUrl: './admin-reports.css',
})
export class AdminReports {
  private readonly api = inject(AdminApi);

  protected readonly tab = signal<Tab>('open');
  protected readonly openReports = signal<ReportView[]>([]);
  protected readonly resolvedReports = signal<ReportView[]>([]);
  protected readonly blocks = signal<BlockView[]>([]);
  protected readonly loading = signal(true);
  protected readonly error = signal('');
  protected readonly notice = signal('');

  // "Administrator decision" pop-up
  protected readonly reviewing = signal<ReportView | null>(null);
  protected readonly action = signal<ReportAction | ''>('');
  protected readonly note = signal('');

  // "Unblock" pop-up
  protected readonly unblocking = signal<BlockView | null>(null);
  protected readonly unblockReason = signal('');

  protected readonly sending = signal(false);
  protected readonly dialogError = signal('');

  /** The decisions this report allows: hiding needs an offer, blocking needs an unblocked user. */
  protected readonly choices = computed(() => {
    const report = this.reviewing();
    if (!report) return [];
    const list: { value: ReportAction; label: string; help: string }[] = [
      { value: 'DISMISSED', label: 'Dismiss the report', help: 'Nothing is changed. The report is closed.' },
    ];
    if (report.offerId !== null) {
      list.push({
        value: 'OFFER_HIDDEN',
        label: 'Hide the offer',
        help: 'Its pending requests are cancelled. The offer can be restored later.',
      });
    }
    if (!report.reportedBlocked) {
      list.push({
        value: 'USER_BLOCKED',
        label: 'Block the user',
        help: 'The user cannot log in, active requests are cancelled and offers are hidden.',
      });
    }
    return list;
  });

  constructor() {
    this.loadOpen();
    this.loadBlocks();
  }

  protected selectTab(tab: Tab): void {
    this.tab.set(tab);
    this.notice.set('');
    if (tab === 'resolved') this.loadResolved();
  }

  private loadOpen(): void {
    this.loading.set(true);
    this.error.set('');
    this.api.reports('OPEN').subscribe({
      next: (r) => {
        this.openReports.set(r);
        this.loading.set(false);
      },
      error: (err) => {
        this.error.set(errorMessage(err, 'Could not load the reports.'));
        this.loading.set(false);
      },
    });
  }

  private loadResolved(): void {
    this.api.reports('RESOLVED').subscribe({
      next: (r) => this.resolvedReports.set(r),
      error: (err) => this.error.set(errorMessage(err, 'Could not load the resolved reports.')),
    });
  }

  private loadBlocks(): void {
    this.api.blocks().subscribe({
      next: (b) => this.blocks.set(b),
      error: (err) => this.error.set(errorMessage(err, 'Could not load the blocked users.')),
    });
  }

  // ----- decision pop-up -----

  protected openReview(report: ReportView): void {
    this.reviewing.set(report);
    this.action.set('');
    this.note.set('');
    this.dialogError.set('');
  }

  protected closeReview(): void {
    this.reviewing.set(null);
  }

  protected submitReview(): void {
    const report = this.reviewing();
    const action = this.action();
    if (!report) return;
    if (action === '') {
      this.dialogError.set('Choose a decision.');
      return;
    }
    if (!this.note().trim()) {
      this.dialogError.set('Please write a short note for your decision.');
      return;
    }
    this.sending.set(true);
    this.dialogError.set('');
    this.api.resolve(report.reportId, action, this.note().trim()).subscribe({
      next: (result) => {
        this.sending.set(false);
        this.reviewing.set(null);
        this.error.set('');
        this.notice.set(result.message);
        this.loadOpen();
        this.loadBlocks();
        if (this.tab() === 'resolved') this.loadResolved();
      },
      error: (err) => {
        this.sending.set(false);
        this.dialogError.set(errorMessage(err, 'Could not save your decision.'));
      },
    });
  }

  // ----- unblock pop-up -----

  protected openUnblock(block: BlockView): void {
    this.unblocking.set(block);
    this.unblockReason.set('');
    this.dialogError.set('');
  }

  protected closeUnblock(): void {
    this.unblocking.set(null);
  }

  protected submitUnblock(): void {
    const block = this.unblocking();
    if (!block) return;
    if (!this.unblockReason().trim()) {
      this.dialogError.set('Please give a reason for unblocking.');
      return;
    }
    this.sending.set(true);
    this.dialogError.set('');
    this.api.unblock(block.blockId, this.unblockReason().trim()).subscribe({
      next: (result) => {
        this.sending.set(false);
        this.unblocking.set(null);
        this.error.set('');
        this.notice.set(result.message);
        this.loadBlocks();
        this.loadOpen();
      },
      error: (err) => {
        this.sending.set(false);
        this.dialogError.set(errorMessage(err, 'Could not unblock the user.'));
      },
    });
  }

  // ----- text helpers -----

  /** NO_CONFIRMATION -> "No confirmation" */
  protected reasonLabel(code: string): string {
    const text = code.replace(/_/g, ' ').toLowerCase();
    return text.charAt(0).toUpperCase() + text.slice(1);
  }

  protected targetText(r: ReportView): string {
    if (r.targetType === 'OFFER') return `Offer: ${r.offerTitle} (${r.offerStatus})`;
    if (r.targetType === 'REQUEST') return `Request for: ${r.requestOfferTitle}`;
    return 'The user';
  }

  protected actionText(action: ReportAction | null): string {
    if (action === 'OFFER_HIDDEN') return 'Offer hidden';
    if (action === 'USER_BLOCKED') return 'User blocked';
    return 'Dismissed';
  }
}
