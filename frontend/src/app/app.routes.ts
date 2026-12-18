import { Routes } from '@angular/router';

import { authGuard } from './core/auth.guard';
import { adminGuard } from './core/admin.guard';
import { studentGuard } from './core/student.guard';

import { BrowseOffers } from './pages/browse-offers/browse-offers';
import { OfferDetails } from './pages/offer-details/offer-details';
import { PostOffer } from './pages/post-offer/post-offer';
import { Placeholder } from './pages/placeholder/placeholder';

import { Register } from './pages/register/register';
import { Verify } from './pages/verify/verify';
import { Login } from './pages/login/login';
import { ResetPassword } from './pages/reset-password/reset-password';

import { MyActivity } from './features/my-activity/my-activity';
import { MyCredits } from './pages/my-credits/my-credits';
import { AdminReports } from './pages/admin-reports/admin-reports';
import { Profile } from './pages/profile/profile';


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

  // My Activity 
  { path: 'my-activity', component: MyActivity, canActivate: [authGuard] },
  
  // Credits (students only: the administrator is sent to /admin), profile, administrator
  { path: 'credits', component: MyCredits, canActivate: [studentGuard] },
  { path: 'profile/:id', component: Profile, canActivate: [authGuard] },
  { path: 'admin', component: AdminReports, canActivate: [adminGuard] },

  // Anything else
  { path: '**', component: Placeholder, data: { title: 'Page not found', owner: 'nobody' } },
];