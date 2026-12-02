import { DatePipe } from '@angular/common';
import { Component, inject, input, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { Observable } from 'rxjs';
import { ApiService } from '../core/api.service';
import { difficultyLabel, errorMessage, hikeStatusLabel } from '../core/labels';
import { HikeSummary } from '../core/models';

/**
 * Randonnées gérées : celles de l'organisateur, ou toutes pour un administrateur.
 * Cas d'utilisation Annuler une randonnée ; en mode administrateur, déclenchement manuel
 * de Fermer une randonnée et Envoyer un rappel (tests et démonstration).
 */
@Component({
  selector: 'app-managed-hikes',
  imports: [DatePipe, FormsModule, RouterLink],
  template: `
    @if (success()) {
      <div class="alert alert-success" role="status">{{ success() }}</div>
    }
    @if (error()) {
      <div class="alert alert-error" role="alert">{{ error() }}</div>
    }
    @if (loading()) {
      <p class="empty">Chargement…</p>
    } @else if (hikes().length === 0) {
      <div class="panel empty">Aucune randonnée pour le moment.</div>
    } @else {
      <div class="panel table-wrap">
        <table class="table">
          <thead>
            <tr><th>Randonnée</th><th>Date</th><th>Difficulté</th><th>Statut</th><th>Inscrits</th><th>Attente</th><th></th></tr>
          </thead>
          <tbody>
            @for (h of hikes(); track h.hikeId) {
              <tr>
                <td><a [routerLink]="['/randonnees', h.hikeId]">{{ h.title }}</a><br /><span class="muted">{{ h.trailName }} · {{ h.organizerName }}</span></td>
                <td>{{ h.startDateTime | date: 'd MMM y, HH:mm' }}<br /><span class="muted">limite : {{ h.signUpDeadline | date: 'd MMM' }}</span></td>
                <td><span class="chip chip-{{ h.difficulty }}">{{ difficulty[h.difficulty] }}</span></td>
                <td><span class="chip chip-{{ h.status }}">{{ status[h.status] }}</span></td>
                <td>{{ h.capacity - h.remainingSpots }} / {{ h.capacity }}</td>
                <td>{{ h.waitlistCount }}</td>
                <td><div class="row-actions">
                  @if (adminMode() && (h.status === 'OPEN' || h.status === 'FULL')) {
                    <button class="btn btn-ghost btn-sm" type="button" [disabled]="busy()" (click)="close(h)">Fermer</button>
                  }
                  @if (adminMode() && h.status !== 'CANCELLED' && !started(h)) {
                    <button class="btn btn-ghost btn-sm" type="button" [disabled]="busy()" (click)="remind(h)">Rappel</button>
                  }
                  @if (h.status !== 'CANCELLED' && h.status !== 'COMPLETED' && !started(h)) {
                    <button class="btn btn-danger btn-sm" type="button" [disabled]="busy()" (click)="toCancel.set(h)">Annuler</button>
                  }
                </div></td>
              </tr>
            }
          </tbody>
        </table>
      </div>
    }

    @if (toCancel(); as h) {
      <div class="modal-backdrop" (click)="toCancel.set(null)">
        <form class="panel modal" (click)="$event.stopPropagation()" (ngSubmit)="cancel(h)" role="dialog" aria-modal="true" aria-labelledby="cancel-title">
          <h2 id="cancel-title">Annuler « {{ h.title }} »</h2>
          <p class="muted">Les inscriptions confirmées et en attente seront annulées, et chaque participant recevra un courriel avec le motif.</p>
          <div class="field">
            <label for="reason">Motif de l'annulation</label>
            <textarea id="reason" class="input" name="reason" [(ngModel)]="reason" required></textarea>
          </div>
          <div class="actions">
            <button class="btn btn-danger" type="submit" [disabled]="busy() || !reason.trim()">Confirmer l'annulation</button>
            <button class="btn btn-ghost" type="button" (click)="toCancel.set(null)">Retour</button>
          </div>
        </form>
      </div>
    }
  `,
  styles: `.row-actions { display: flex; gap: .4rem; flex-wrap: wrap; justify-content: flex-end; }`,
})
export class ManagedHikesComponent {
  private readonly api = inject(ApiService);

  readonly adminMode = input(false);

  protected readonly hikes = signal<HikeSummary[]>([]);
  protected readonly loading = signal(true);
  protected readonly busy = signal(false);
  protected readonly error = signal<string | null>(null);
  protected readonly success = signal<string | null>(null);
  protected readonly toCancel = signal<HikeSummary | null>(null);
  protected reason = '';
  protected readonly difficulty = difficultyLabel;
  protected readonly status = hikeStatusLabel;

  constructor() {
    this.reload();
  }

  /** Une randonnée commencée ne peut plus être annulée ni faire l'objet d'un rappel. */
  protected started(h: HikeSummary): boolean {
    return new Date(h.startDateTime) <= new Date();
  }

  reload(): void {
    this.api.managedHikes().subscribe({
      next: (h) => {
        this.hikes.set(h);
        this.loading.set(false);
      },
      error: (e) => {
        this.error.set(errorMessage(e));
        this.loading.set(false);
      },
    });
  }

  protected cancel(h: HikeSummary): void {
    this.run(this.api.cancelHike(h.hikeId, this.reason.trim()), `« ${h.title} » est annulée ; les participants ont été avisés.`, () => {
      this.toCancel.set(null);
      this.reason = '';
    });
  }

  protected close(h: HikeSummary): void {
    this.run(this.api.closeHike(h.hikeId), `« ${h.title} » est fermée.`);
  }

  protected remind(h: HikeSummary): void {
    this.run(this.api.sendReminder(h.hikeId), `Rappel envoyé aux participants confirmés de « ${h.title} ».`);
  }

  private run(request: Observable<void>, message: string, after?: () => void): void {
    this.busy.set(true);
    this.error.set(null);
    this.success.set(null);
    request.subscribe({
      next: () => {
        this.success.set(message);
        this.busy.set(false);
        after?.();
        this.reload();
      },
      error: (e) => {
        this.error.set(errorMessage(e));
        this.busy.set(false);
      },
    });
  }
}
