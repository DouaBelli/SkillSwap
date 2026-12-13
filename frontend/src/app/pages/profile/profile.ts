import { DecimalPipe } from '@angular/common';
import { Component, DestroyRef, inject, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { errorMessage } from '../../core/api';
import { Session } from '../../core/session';
import { ProfileApi, ProfileView } from '../../profile/profile-api';
import { ReportDialog } from '../../shared/report-dialog/report-dialog';

/**
 * Public profile of a student: name, department, year, credits, average rating and active offers.
 * The e-mail is never shown (NFR-5). Other students can report the user from here.
 */
@Component({
  selector: 'app-profile',
  imports: [RouterLink, DecimalPipe, ReportDialog],
  templateUrl: './profile.html',
  styles: `
    .profile-stats { margin: 12px 0 16px; align-items: stretch; }
    .profile-stat { display: flex; flex-direction: column; min-width: 120px; margin: 0; padding: 12px 16px; }
    .profile-stat strong { font-size: 1.3rem; }
  `,
})
export class Profile {
  private readonly api = inject(ProfileApi);
  protected readonly session = inject(Session);

  protected readonly profile = signal<ProfileView | null>(null);
  protected readonly loading = signal(true);
  protected readonly error = signal('');
  protected readonly notice = signal('');
  protected readonly showReport = signal(false);

  constructor() {
    // Follows the id in the address, so going from one profile to another reloads the page.
    inject(ActivatedRoute)
      .paramMap.pipe(takeUntilDestroyed(inject(DestroyRef)))
      .subscribe((params) => this.load(Number(params.get('id'))));
  }

  private load(id: number): void {
    this.loading.set(true);
    this.error.set('');
    this.notice.set('');
    this.profile.set(null);
    if (!Number.isInteger(id) || id <= 0) {
      this.error.set('This user does not exist.');
      this.loading.set(false);
      return;
    }
    this.api.get(id).subscribe({
      next: (p) => {
        this.profile.set(p);
        this.loading.set(false);
      },
      error: (e) => {
        this.error.set(errorMessage(e, 'Could not load this profile.'));
        this.loading.set(false);
      },
    });
  }

  /** Only another student can report: not on your own profile, and the administrator never reports. */
  protected canReport(p: ProfileView): boolean {
    return !p.mine && !this.session.isAdmin();
  }

  protected onReported(message: string): void {
    this.showReport.set(false);
    this.error.set('');
    this.notice.set(message);
  }
}
