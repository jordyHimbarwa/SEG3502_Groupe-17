import { Component, inject, input, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { AuthService } from '../../core/auth.service';
import { errorMessage } from '../../core/labels';
import { LogoComponent } from '../../layout/logo.component';

/** Cas d'utilisation Se connecter. */
@Component({
  selector: 'app-login-page',
  imports: [FormsModule, RouterLink, LogoComponent],
  template: `
    <div class="container page auth-page">
      <form class="panel auth-card" (ngSubmit)="submit()" #form="ngForm">
        <app-logo />
        <h1 class="page-title">Se <span class="highlight">connecter</span></h1>
        <p class="muted">Accédez à vos inscriptions, à vos randonnées et à votre profil.</p>

        @if (registered) {
          <div class="alert alert-success">Votre compte est créé. Connectez-vous pour vous inscrire à une randonnée.</div>
        }
        @if (expiree()) {
          <div class="alert alert-info">Votre session a expiré. Veuillez vous reconnecter.</div>
        }
        @if (error()) {
          <div class="alert alert-error" role="alert">{{ error() }}</div>
        }

        <div class="field">
          <label for="email">Courriel</label>
          <input id="email" class="input" type="email" name="email" [(ngModel)]="email" required autocomplete="username" />
        </div>
        <div class="field">
          <label for="password">Mot de passe</label>
          <input id="password" class="input" type="password" name="password" [(ngModel)]="password" required autocomplete="current-password" />
        </div>

        <button class="btn btn-primary wide" type="submit" [disabled]="busy() || form.invalid">Se connecter</button>
        <p class="muted small">Pas encore membre ? <a routerLink="/adhesion">Créer un compte avec un code d'invitation</a></p>
      </form>
    </div>
  `,
  styles: `
    .auth-page { display: grid; place-items: center; min-height: 70vh; }
    .auth-card { width: min(440px, 100%); display: grid; gap: 1rem; }
    .wide { width: 100%; margin-top: .5rem; }
    .small { font-size: .85rem; margin: 0; }
  `,
})
export class LoginPage {
  private readonly auth = inject(AuthService);
  private readonly router = inject(Router);

  /** Paramètres de requête : page de retour et session expirée. */
  readonly retour = input<string>();
  readonly expiree = input<string>();

  /** Vrai lorsque l'utilisateur arrive de la page d'adhésion. */
  protected readonly registered = !!history.state?.registered;
  protected email = '';
  protected password = '';
  protected readonly busy = signal(false);
  protected readonly error = signal<string | null>(null);

  protected submit(): void {
    this.busy.set(true);
    this.error.set(null);
    this.auth.logIn(this.email, this.password).subscribe({
      next: () => this.router.navigateByUrl(this.retour() || '/'),
      error: (e) => {
        // Message générique : on ne précise pas lequel des identifiants est erroné.
        this.error.set(e.status === 401 || e.status === 400 ? 'Courriel ou mot de passe invalide.' : errorMessage(e));
        this.password = '';
        this.busy.set(false);
      },
    });
  }
}
