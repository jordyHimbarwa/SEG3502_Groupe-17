import { DatePipe } from '@angular/common';
import { Component, inject, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { ApiService } from '../../core/api.service';
import { difficultyLabel, errorMessage, hikeStatusLabel, signUpStatusLabel } from '../../core/labels';
import { MySignUp } from '../../core/models';

/** Inscriptions du randonneur et cas d'utilisation Annuler une inscription. */
@Component({
  selector: 'app-my-sign-ups-page',
  imports: [DatePipe, RouterLink],
  template: `
    <div class="container page">
      <p class="eyebrow">Mon espace</p>
      <h1 class="page-title">Mes <span class="highlight">inscriptions</span></h1>

      @if (success()) {
        <div class="alert alert-success" role="status">{{ success() }}</div>
      }
      @if (error()) {
        <div class="alert alert-error" role="alert">{{ error() }}</div>
      }

      @if (loading()) {
        <p class="empty">Chargement…</p>
      } @else if (signUps().length === 0) {
        <div class="panel empty">
          <h3>Aucune inscription pour le moment</h3>
          <a class="btn btn-primary" routerLink="/">Parcourir les randonnées</a>
        </div>
      } @else {
        <div class="panel table-wrap">
          <table class="table">
            <thead>
              <tr><th>Randonnée</th><th>Date</th><th>Difficulté</th><th>Statut</th><th>Mon inscription</th><th></th></tr>
            </thead>
            <tbody>
              @for (s of signUps(); track s.signUpId) {
                <tr>
                  <td><a [routerLink]="['/randonnees', s.hike.hikeId]">{{ s.hike.title }}</a><br /><span class="muted">{{ s.hike.trailName }}</span></td>
                  <td>{{ s.hike.startDateTime | date: "d MMM y, HH:mm" }}</td>
                  <td><span class="chip chip-{{ s.hike.difficulty }}">{{ difficulty[s.hike.difficulty] }}</span></td>
                  <td><span class="chip chip-{{ s.hike.status }}">{{ hikeStatus[s.hike.status] }}</span></td>
                  <td>
                    <span class="chip chip-{{ s.status }}">{{ signUpStatus[s.status] }}</span>
                    @if (s.waitlistPosition) {
                      <span class="muted"> · position {{ s.waitlistPosition }}</span>
                    }
                  </td>
                  <td>
                    @if (s.cancellable) {
                      <button class="btn btn-danger btn-sm" type="button" [disabled]="busy()" (click)="cancel(s)">Annuler</button>
                    }
                  </td>
                </tr>
              }
            </tbody>
          </table>
        </div>
      }
    </div>
  `,
})
export class MySignUpsPage {
  private readonly api = inject(ApiService);
  protected readonly signUps = signal<MySignUp[]>([]);
  protected readonly loading = signal(true);
  protected readonly busy = signal(false);
  protected readonly error = signal<string | null>(null);
  protected readonly success = signal<string | null>(null);
  protected readonly difficulty = difficultyLabel;
  protected readonly hikeStatus = hikeStatusLabel;
  protected readonly signUpStatus = signUpStatusLabel;

  constructor() {
    this.load();
  }

  private load(): void {
    this.api.mySignUps().subscribe({
      next: (s) => {
        this.signUps.set(s);
        this.loading.set(false);
      },
      error: (e) => {
        this.error.set(errorMessage(e));
        this.loading.set(false);
      },
    });
  }

  protected cancel(signUp: MySignUp): void {
    if (!confirm(`Annuler votre inscription à « ${signUp.hike.title} » ?`)) return;
    this.busy.set(true);
    this.error.set(null);
    this.success.set(null);
    this.api.cancelSignUp(signUp.signUpId).subscribe({
      next: () => {
        this.success.set(`Votre inscription à « ${signUp.hike.title} » est annulée.`);
        this.busy.set(false);
        this.load();
      },
      error: (e) => {
        this.error.set(errorMessage(e));
        this.busy.set(false);
      },
    });
  }
}
