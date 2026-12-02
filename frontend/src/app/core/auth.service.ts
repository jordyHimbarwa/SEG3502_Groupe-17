import { HttpClient } from '@angular/common/http';
import { Injectable, computed, inject, signal } from '@angular/core';
import { Router } from '@angular/router';
import { Observable, firstValueFrom, tap } from 'rxjs';
import { Session, UserRole } from './models';

/** Session de l'utilisateur (cas d'utilisation Se connecter / Se déconnecter). */
@Injectable({ providedIn: 'root' })
export class AuthService {
  private readonly http = inject(HttpClient);
  private readonly router = inject(Router);

  readonly session = signal<Session | null>(null);
  readonly isLoggedIn = computed(() => this.session() !== null);
  readonly isHiker = computed(() => this.hasRole('HIKER'));
  readonly isOrganizer = computed(() => this.hasRole('ORGANIZER'));
  readonly isAdministrator = computed(() => this.hasRole('ADMINISTRATOR'));

  hasRole(role: UserRole): boolean {
    return this.session()?.roles.includes(role) ?? false;
  }

  /** Restaure la session au démarrage ; dépose aussi le cookie XSRF-TOKEN. */
  async restore(): Promise<void> {
    try {
      const response = await firstValueFrom(this.http.get<Session>('/api/auth/session', { observe: 'response' }));
      this.session.set(response.status === 200 ? response.body : null);
    } catch {
      this.session.set(null);
    }
  }

  logIn(email: string, password: string): Observable<Session> {
    return this.http.post<Session>('/api/auth/login', { email, password }).pipe(tap((s) => this.session.set(s)));
  }

  /** Ferme la session et affiche la liste publique des randonnées ouvertes. */
  logOut(): void {
    this.http.post<void>('/api/auth/logout', {}).subscribe({
      complete: () => this.afterLogout(),
      error: () => this.afterLogout(),
    });
  }

  /** Appelé lorsque le serveur répond 401 : la session a expiré. */
  expire(): void {
    this.session.set(null);
  }

  private afterLogout(): void {
    this.session.set(null);
    // Nouveau jeton CSRF pour le visiteur.
    this.http.get('/api/auth/session').subscribe({ error: () => undefined });
    this.router.navigateByUrl('/');
  }
}
