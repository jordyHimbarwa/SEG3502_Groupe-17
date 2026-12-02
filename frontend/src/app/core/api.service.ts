import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import {
  CreateHikeRequest,
  HikeDetails,
  HikeSummary,
  HikerProfile,
  LeaderCertification,
  MembershipStatus,
  MySignUp,
  RegisterHikerRequest,
  SearchCriteria,
  SignUpResult,
  Trail,
  TrailUsageReport,
  UpdateProfileRequest,
} from './models';

/** Client de l'API REST ; chaque méthode correspond à une commande de la couche application. */
@Injectable({ providedIn: 'root' })
export class ApiService {
  private readonly http = inject(HttpClient);

  // Parcourir les randonnées
  searchHikes(criteria: SearchCriteria): Observable<HikeSummary[]> {
    let params = new HttpParams();
    if (criteria.trailName?.trim()) params = params.set('trailName', criteria.trailName.trim());
    if (criteria.date) params = params.set('date', criteria.date);
    if (criteria.difficulty) params = params.set('difficulty', criteria.difficulty);
    return this.http.get<HikeSummary[]>('/api/hikes', { params });
  }

  recommendedHikes(): Observable<HikeSummary[]> {
    return this.http.get<HikeSummary[]>('/api/me/recommended-hikes');
  }

  hike(hikeId: string): Observable<HikeDetails> {
    return this.http.get<HikeDetails>(`/api/hikes/${hikeId}`);
  }

  // S'inscrire / Annuler une inscription
  signUp(hikeId: string): Observable<SignUpResult> {
    return this.http.post<SignUpResult>(`/api/hikes/${hikeId}/sign-ups`, {});
  }

  mySignUps(): Observable<MySignUp[]> {
    return this.http.get<MySignUp[]>('/api/me/sign-ups');
  }

  cancelSignUp(signUpId: string): Observable<void> {
    return this.http.delete<void>(`/api/me/sign-ups/${signUpId}`);
  }

  // Enregistrer / Mettre à jour un randonneur
  register(request: RegisterHikerRequest): Observable<{ id: string }> {
    return this.http.post<{ id: string }>('/api/hikers', request);
  }

  profile(): Observable<HikerProfile> {
    return this.http.get<HikerProfile>('/api/me/profile');
  }

  updateProfile(request: UpdateProfileRequest): Observable<void> {
    return this.http.put<void>('/api/me/profile', request);
  }

  // Créer / Annuler une randonnée
  organizerTrails(): Observable<Trail[]> {
    return this.http.get<Trail[]>('/api/me/trails');
  }

  createHike(request: CreateHikeRequest): Observable<{ id: string }> {
    return this.http.post<{ id: string }>('/api/hikes', request);
  }

  managedHikes(): Observable<HikeSummary[]> {
    return this.http.get<HikeSummary[]>('/api/me/managed-hikes');
  }

  cancelHike(hikeId: string, reason: string): Observable<void> {
    return this.http.post<void>(`/api/hikes/${hikeId}/cancellation`, { reason });
  }

  // Administration
  hikers(): Observable<HikerProfile[]> {
    return this.http.get<HikerProfile[]>('/api/admin/hikers');
  }

  updateMembershipStatus(hikerId: string, membershipStatus: MembershipStatus): Observable<void> {
    return this.http.put<void>(`/api/admin/hikers/${hikerId}/membership-status`, { membershipStatus });
  }

  recordCertification(hikerId: string, certification: LeaderCertification): Observable<void> {
    return this.http.put<void>(`/api/admin/hikers/${hikerId}/leader-certification`, certification);
  }

  reportTrails(): Observable<Trail[]> {
    return this.http.get<Trail[]>('/api/admin/trails');
  }

  trailUsageReport(trailId: string, startDate: string, endDate: string): Observable<TrailUsageReport> {
    const params = new HttpParams().set('trailId', trailId).set('startDate', startDate).set('endDate', endDate);
    return this.http.get<TrailUsageReport>('/api/admin/reports/trail-usage', { params });
  }

  // Ordonnanceur (déclenchement manuel)
  closeDueHikes(): Observable<{ count: number }> {
    return this.http.post<{ count: number }>('/api/admin/scheduler/close-due-hikes', {});
  }

  sendDueReminders(): Observable<{ count: number }> {
    return this.http.post<{ count: number }>('/api/admin/scheduler/send-due-reminders', {});
  }

  closeHike(hikeId: string): Observable<void> {
    return this.http.post<void>(`/api/admin/hikes/${hikeId}/close`, {});
  }

  sendReminder(hikeId: string): Observable<void> {
    return this.http.post<void>(`/api/admin/hikes/${hikeId}/send-reminder`, {});
  }
}
