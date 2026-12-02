import { DatePipe, DecimalPipe } from '@angular/common';
import { Component, computed, inject, input, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { Observable } from 'rxjs';
import { ApiService } from '../../core/api.service';
import { AuthService } from '../../core/auth.service';
import { difficultyLabel, errorMessage, formatDuration, formatSeason, hikeStatusLabel, signUpStatusLabel } from '../../core/labels';
import { HikeDetails } from '../../core/models';
import { TrailMapComponent } from '../../map/trail-map.component';

/** Détails d'une randonnée : S'inscrire à une randonnée, Annuler une inscription, carte (bonus). */
@Component({
  selector: 'app-hike-detail-page',
  imports: [DatePipe, DecimalPipe, RouterLink, TrailMapComponent],
  templateUrl: './hike-detail.page.html',
  styles: `
    .banner { background: var(--card-gradient); border-radius: var(--radius-lg); padding: 2rem; margin-bottom: 1.5rem; box-shadow: var(--shadow); }
    .banner h1 { font-size: clamp(1.6rem, 3.5vw, 2.4rem); }
    .banner .chips { display: flex; gap: .5rem; flex-wrap: wrap; margin-top: .75rem; }
    .back { display: inline-block; margin-bottom: 1rem; font-size: .85rem; }
    .action-box { background: var(--surface-2); border-radius: var(--radius); padding: 1.25rem; margin-top: 1.25rem; }
    .action-box h3 { font-size: 1rem; text-transform: uppercase; letter-spacing: .05em; }
    .description { white-space: pre-line; color: var(--text-muted); }
    .coords { font-family: ui-monospace, monospace; font-size: .85rem; }
  `,
})
export class HikeDetailPage {
  private readonly api = inject(ApiService);
  protected readonly auth = inject(AuthService);

  /** Paramètre de route :hikeId (liaison des entrées du routeur). */
  readonly hikeId = input.required<string>();

  protected readonly details = signal<HikeDetails | null>(null);
  protected readonly loading = signal(true);
  protected readonly busy = signal(false);
  protected readonly error = signal<string | null>(null);
  protected readonly success = signal<string | null>(null);

  protected readonly difficulty = difficultyLabel;
  protected readonly hikeStatus = hikeStatusLabel;
  protected readonly signUpStatus = signUpStatusLabel;
  protected readonly duration = formatDuration;
  protected readonly season = formatSeason;

  protected readonly acceptsSignUps = computed(() => {
    const status = this.details()?.summary.status;
    return status === 'OPEN' || status === 'FULL';
  });

  ngOnInit(): void {
    this.load();
  }

  protected load(): void {
    this.loading.set(true);
    this.api.hike(this.hikeId()).subscribe({
      next: (d) => {
        this.details.set(d);
        this.loading.set(false);
      },
      error: (e) => {
        this.error.set(e.status === 404 ? "Cette randonnée n'existe pas ou n'est plus ouverte." : errorMessage(e));
        this.loading.set(false);
      },
    });
  }

  protected signUp(): void {
    this.run(this.api.signUp(this.hikeId()), (r) =>
      r.status === 'CONFIRMED'
        ? 'Inscription confirmée ! Un courriel de confirmation vous a été envoyé.'
        : `La randonnée est complète : vous êtes en position ${r.waitlistPosition} de la liste d'attente. Un courriel vous a été envoyé.`,
    );
  }

  protected cancelSignUp(): void {
    const id = this.details()?.mySignUpId;
    if (!id || !confirm('Annuler votre inscription à cette randonnée ?')) return;
    this.run(this.api.cancelSignUp(id), () => 'Votre inscription est annulée.');
  }

  private run<T>(request: Observable<T>, message: (result: T) => string): void {
    this.busy.set(true);
    this.error.set(null);
    this.success.set(null);
    request.subscribe({
      next: (result) => {
        this.success.set(message(result));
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
