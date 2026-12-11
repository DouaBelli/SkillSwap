import { Routes } from '@angular/router';

import { authGuard } from './core/auth.guard';
import { adminGuard } from './core/admin.guard';

import { BrowseOffers } from './pages/browse-offers/browse-offers';
import { OfferDetails } from './pages/offer-details/offer-details';
import { PostOffer } from './pages/post-offer/post-offer';
import { Placeholder } from './pages/placeholder/placeholder';

import { Register } from './pages/register/register';
import { Verify } from './pages/verify/verify';
import { Login } from './pages/login/login';
import { ResetPassword } from './pages/reset-password/reset-password';

import { MyActivity } from './features/my-activity/my-activity';
import { RequestHelpPreview } from './features/offers/components/request-help-preview/request-help-preview';

export const routes: Routes = [
  { path: '', pathMatch: 'full', redirectTo: 'offers' },

  // Authentication
  { path: 'register', component: Register },
  { path: 'verify', component: Verify },
  { path: 'login', component: Login },
  { path: 'reset-password', component: ResetPassword },

  // Offers
  { path: 'offers', component: BrowseOffers, canActivate: [authGuard] },
  { path: 'offers/new', component: PostOffer, canActivate: [authGuard] },
  { path: 'offers/:id/edit', component: PostOffer, canActivate: [authGuard] },
  { path: 'offers/:id', component: OfferDetails, canActivate: [authGuard] },

  // My Activity and Request Help
  { path: 'my-activity', component: MyActivity, canActivate: [authGuard] },
  { path: 'request-help', component: RequestHelpPreview, canActivate: [authGuard] },

  // Screens still to be built (replace Placeholder with the real component later)
  { path: 'credits', component: Placeholder, canActivate: [authGuard],
    data: { title: 'My credits and certificates', owner: 'Person 2' } },
  { path: 'profile/:id', component: Placeholder, canActivate: [authGuard],
    data: { title: 'Profile', owner: 'Person 1' } },
  { path: 'admin', component: Placeholder, canActivate: [adminGuard],
    data: { title: 'Admin reports', owner: 'Person 1' } },

  // Anything else
  { path: '**', component: Placeholder, data: { title: 'Page not found', owner: 'nobody' } },
];