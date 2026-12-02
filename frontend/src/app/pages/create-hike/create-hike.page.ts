import { DecimalPipe } from '@angular/common';
import { Component, computed, inject, signal } from '@angular/core';
import { toSignal } from '@angular/core/rxjs-interop';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { ApiService } from '../../core/api.service';
import { difficultyLabel, errorMessage, formatSeason } from '../../core/labels';
import { Coordinates, Trail } from '../../core/models';
import { TrailMapComponent } from '../../map/trail-map.component';

/** Cas d'utilisation Créer une randonnée, avec choix du point de rencontre sur la carte (bonus). */
@Component({
  selector: 'app-create-hike-page',
  imports: [ReactiveFormsModule, RouterLink, DecimalPipe, TrailMapComponent],
  templateUrl: './create-hike.page.html',
  styles: `
    .trail-info { display: flex; gap: .5rem; flex-wrap: wrap; align-items: center; font-size: .85rem; margin-top: .5rem; }
    .coords { font-family: ui-monospace, monospace; display: block; }
    .remove { margin-top: .6rem; }
    h2 { font-size: 1rem; text-transform: uppercase; letter-spacing: .06em; }
  `,
})
export class CreateHikePage {
  private readonly api = inject(ApiService);
  private readonly router = inject(Router);
  private readonly fb = inject(FormBuilder).nonNullable;

  protected readonly difficulty = difficultyLabel;
  protected readonly season = formatSeason;
  protected readonly trails = signal<Trail[]>([]);
  protected readonly meetingPoint = signal<Coordinates | null>(null);
  protected readonly busy = signal(false);
  protected readonly error = signal<string | null>(null);

  protected readonly form = this.fb.group({
    trailId: ['', Validators.required],
    title: ['', Validators.required],
    description: [''],
    date: ['', Validators.required],
    time: ['09:00', Validators.required],
    durationHours: [3, [Validators.required, Validators.min(0.25), Validators.max(24)]],
    signUpDeadline: ['', Validators.required],
    capacity: [12, [Validators.required, Validators.min(1)]],
  });

  private readonly trailId = toSignal(this.form.controls.trailId.valueChanges, { initialValue: '' });
  protected readonly trail = computed(() => this.trails().find((t) => t.trailId === this.trailId()) ?? null);

  constructor() {
    this.api.organizerTrails().subscribe({
      next: (t) => this.trails.set(t),
      error: (e) => this.error.set(errorMessage(e)),
    });
    // Nouveau sentier : le point de rencontre proposé est l'accès au sentier.
    this.form.controls.trailId.valueChanges.subscribe(() => this.meetingPoint.set(this.trail()?.startLocation ?? null));
  }

  protected selectPoint(point: Coordinates): void {
    this.meetingPoint.set(point);
  }

  protected submit(): void {
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      this.error.set('Veuillez remplir tous les champs obligatoires.');
      return;
    }
    const v = this.form.getRawValue();
    this.busy.set(true);
    this.error.set(null);
    this.api
      .createHike({
        trailId: v.trailId,
        title: v.title,
        description: v.description,
        startDateTime: `${v.date}T${v.time}:00`,
        expectedDurationMinutes: Math.round(v.durationHours * 60),
        signUpDeadline: v.signUpDeadline,
        capacity: v.capacity,
        meetingPoint: this.meetingPoint(),
      })
      .subscribe({
        next: ({ id }) => this.router.navigate(['/randonnees', id]),
        error: (e) => {
          this.error.set(errorMessage(e));
          this.busy.set(false);
        },
      });
  }
}
