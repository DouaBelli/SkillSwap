import { Component, computed, inject, input, output, signal } from '@angular/core';
import { errorMessage } from '../../core/api';
import { REPORT_REASONS, ReportApi, ReportType } from '../../reports/report-api';

/**
 * The "Report" pop-up (reason and note). Used on Offer details and My activity.
 *
 * type / targetId   what is reported (an offer, a user, or a request)
 * heading           the title, e.g. "Report this offer"
 * noConfirmation    true for the volunteer's "Report no confirmation" (the reason is fixed)
 * closed            the user pressed Cancel
 * reported          the report was saved; carries the success message
 */
@Component({
  selector: 'app-report-dialog',
  templateUrl: './report-dialog.html',
})
export class ReportDialog {
  private readonly api = inject(ReportApi);

  readonly type = input.required<ReportType>();
  readonly targetId = input.required<number>();
  readonly heading = input('Report a problem');
  readonly noConfirmation = input(false);

  readonly closed = output<void>();
  readonly reported = output<string>();

  protected readonly reasons = REPORT_REASONS;
  protected readonly reason = signal('');
  protected readonly note = signal('');
  protected readonly sending = signal(false);
  protected readonly error = signal('');

  private readonly chosenReason = computed(() =>
    this.noConfirmation() ? 'NO_CONFIRMATION' : this.reason(),
  );

  protected send(): void {
    if (!this.chosenReason()) {
      this.error.set('Please choose a reason.');
      return;
    }
    this.sending.set(true);
    this.error.set('');
    this.api
      .create({
        type: this.type(),
        targetId: this.targetId(),
        reasonCode: this.chosenReason(),
        note: this.note().trim() || undefined,
      })
      .subscribe({
        next: (result) => {
          this.sending.set(false);
          this.reported.emit(result.message);
        },
        error: (err) => {
          this.sending.set(false);
          this.error.set(errorMessage(err, 'Could not send your report.'));
        },
      });
  }
}
