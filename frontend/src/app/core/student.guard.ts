import { inject } from '@angular/core';
import { CanActivateFn, Router } from '@angular/router';
import { Session } from './session';

/**
 * Pages only students use (My credits). Not logged in = sent to Login.
 * The administrator has no credits, so they are sent to the Admin page instead.
 * The server refuses these calls for the administrator too (403).
 */
export const studentGuard: CanActivateFn = () => {
  const session = inject(Session);
  const router = inject(Router);
  if (!session.isLoggedIn()) return router.createUrlTree(['/login']);
  return session.isAdmin() ? router.createUrlTree(['/admin']) : true;
};
