import { Component, inject, signal } from '@angular/core';
import { RouterLink, RouterLinkActive } from '@angular/router';
import { AuthService } from '../core/auth.service';
import { LogoComponent } from './logo.component';

@Component({
  selector: 'app-header',
  imports: [RouterLink, RouterLinkActive, LogoComponent],
  template: `
    <header class="header">
      <div class="container bar">
        <a routerLink="/" class="brand" aria-label="Accueil — Club Cairn"><app-logo /></a>

        <button class="menu-toggle" type="button" (click)="open.set(!open())" [attr.aria-expanded]="open()" aria-label="Menu">☰</button>

        <nav class="nav" [class.open]="open()" (click)="open.set(false)">
          <a routerLink="/" routerLinkActive="active" [routerLinkActiveOptions]="{ exact: true }">Randonnées</a>
          @if (auth.isHiker()) {
            <a routerLink="/mes-inscriptions" routerLinkActive="active">Mes inscriptions</a>
            <a routerLink="/profil" routerLinkActive="active">Profil</a>
          }
          @if (auth.isOrganizer()) {
            <a routerLink="/organisateur" routerLinkActive="active">Organiser</a>
          }
          @if (auth.isAdministrator()) {
            <a routerLink="/administration" routerLinkActive="active">Administration</a>
          }

          <span class="spacer"></span>

          @if (auth.session(); as session) {
            <span class="user" title="{{ session.email }}">{{ session.displayName }}</span>
            <button class="btn btn-ghost btn-sm" type="button" (click)="auth.logOut()">Se déconnecter</button>
          } @else {
            <a routerLink="/adhesion" routerLinkActive="active">Devenir membre</a>
            <a class="btn btn-primary" routerLink="/connexion">Se connecter</a>
          }
        </nav>
      </div>
    </header>
  `,
  styles: `
    .header { position: sticky; top: 0; z-index: 1000; background: rgba(11, 13, 51, .82);
      backdrop-filter: blur(10px); border-bottom: 1px solid rgba(255,255,255,.06); }
    .bar { display: flex; align-items: center; gap: 1.5rem; min-height: 72px; }
    .brand { text-decoration: none; }
    .nav { display: flex; align-items: center; gap: 1.6rem; flex: 1; }
    .nav a:not(.btn) { color: #fff; font-size: .78rem; font-weight: 700; letter-spacing: .08em; text-transform: uppercase;
      text-decoration: none; padding: .35rem 0; border-bottom: 2px solid transparent; }
    .nav a:not(.btn):hover, .nav a.active { border-bottom-color: var(--accent); }
    .spacer { flex: 1; }
    .user { color: var(--text-muted); font-size: .82rem; font-weight: 600; }
    .menu-toggle { display: none; margin-left: auto; background: none; border: 0; color: #fff; font-size: 1.6rem; cursor: pointer; }
    @media (max-width: 960px) {
      .menu-toggle { display: block; }
      .nav { display: none; position: absolute; top: 72px; left: 0; right: 0; flex-direction: column; align-items: flex-start;
        padding: 1.25rem 1.5rem; background: var(--bg-deep); border-bottom: 1px solid var(--border); }
      .nav.open { display: flex; }
      .spacer { display: none; }
    }
  `,
})
export class HeaderComponent {
  protected readonly auth = inject(AuthService);
  protected readonly open = signal(false);
}
