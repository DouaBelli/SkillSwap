import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { API_URL } from '../core/api';

/** One active offer on a profile. */
export interface ProfileOffer {
  offerId: number;
  title: string;
  categoryName: string;
}

/** Same shape as ProfileDtos.ProfileView in the backend. There is no e-mail on purpose. */
export interface ProfileView {
  userId: number;
  fullName: string;
  department: string;
  yearOfStudy: number;
  totalCredits: number;
  /** null while the student has fewer than 3 ratings */
  averageRating: number | null;
  ratingCount: number;
  activeOffers: number;
  offers: ProfileOffer[];
  /** true on your own profile */
  mine: boolean;
}

@Injectable({ providedIn: 'root' })
export class ProfileApi {
  private readonly http = inject(HttpClient);

  get(userId: number): Observable<ProfileView> {
    return this.http.get<ProfileView>(`${API_URL}/users/${userId}/profile`);
  }
}
