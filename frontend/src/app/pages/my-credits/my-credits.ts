import { DatePipe } from '@angular/common';
import { HttpErrorResponse } from '@angular/common/http';
import { Component, computed, inject, signal } from '@angular/core';
import { errorMessage } from '../../core/api';
import { CreditApi } from '../../credits/credit-api';
import { CertificateItem, CreditSummary } from '../../credits/credit-models';

/** My credits and certificates: total, progress to the next certificate, history, PDF downloads. */
@Component({
  selector: 'app-my-credits',
  imports: [DatePipe],
  templateUrl: './my-credits.html',
  styleUrl: './my-credits.css',
})
export class MyCredits {
  private readonly api = inject(CreditApi);

  protected readonly summary = signal<CreditSummary | null>(null);
  protected readonly loading = signal(true);
  protected readonly error = signal('');
  protected readonly notice = signal('');
  protected readonly downloadingId = signal<number | null>(null);

  /** 0 to 100, how close the volunteer is to the next certificate. */
  protected readonly progress = computed(() => {
    const s = this.summary();
    if (!s || s.nextMilestone === null) return 100;
    return Math.min(100, Math.round((s.totalCredits / s.nextMilestone) * 100));
  });

  constructor() {
    this.load();
  }

  protected load(): void {
    this.loading.set(true);
    this.error.set('');
    this.api.summary().subscribe({
      next: (s) => {
        this.summary.set(s);
        this.loading.set(false);
      },
      error: (err) => {
        this.error.set(errorMessage(err, 'Could not load your credits.'));
        this.loading.set(false);
      },
    });
  }

  protected download(cert: CertificateItem): void {
    this.downloadingId.set(cert.certificateId);
    this.error.set('');
    this.notice.set('');
    this.api.certificatePdf(cert.certificateId).subscribe({
      next: (blob) => {
        const url = URL.createObjectURL(blob);
        const link = document.createElement('a');
        link.href = url;
        link.download = `skillswap-certificate-${cert.creditsRequired}-credits.pdf`;
        link.click();
        URL.revokeObjectURL(url);
        this.downloadingId.set(null);
        this.notice.set('Your certificate was downloaded.');
      },
      error: async (err) => {
        this.downloadingId.set(null);
        this.error.set(await this.downloadError(err));
      },
    });
  }

  /** A failed PDF download arrives as a Blob, so the { message } has to be read out of it. */
  private async downloadError(err: unknown): Promise<string> {
    if (err instanceof HttpErrorResponse && err.error instanceof Blob) {
      try {
        const message = JSON.parse(await err.error.text()).message;
        if (typeof message === 'string' && message) return message;
      } catch {
        // not JSON: use the generic text below
      }
    }
    return errorMessage(err, 'Could not download the certificate.');
  }
}
