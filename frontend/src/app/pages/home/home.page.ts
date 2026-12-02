import { Component, computed, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { AuthService } from '../../core/auth.service';
import { ApiService } from '../../core/api.service';
import { DIFFICULTIES, difficultyLabel, errorMessage, skillLabel } from '../../core/labels';
import { Difficulty, HikeSummary } from '../../core/models';
import { HikeCardComponent } from '../../shared/hike-card.component';
import { MountainsComponent } from '../../shared/mountains.component';

/** Cas d'utilisation Parcourir les randonnées : liste, recherche multicritère et filtre « à mon niveau ». */
@Component({
  selector: 'app-home-page',
  imports: [FormsModule, RouterLink, HikeCardComponent, MountainsComponent],
  templateUrl: './home.page.html',
  styleUrl: './home.page.scss',
})
export class HomePage {
  private readonly api = inject(ApiService);
  protected readonly auth = inject(AuthService);

  protected readonly difficulties = DIFFICULTIES;
  protected readonly difficultyLabel = difficultyLabel;
  protected readonly skillLabel = skillLabel;
  protected readonly icons: Record<Difficulty, string> = { EASY: '●', MODERATE: '◆', DIFFICULT: '▲', VERY_DIFFICULT: '★' };

  protected trailName = '';
  protected date = '';
  protected readonly difficulty = signal<Difficulty | null>(null);
  protected readonly forMyLevel = signal(false);

  protected readonly hikes = signal<HikeSummary[]>([]);
  protected readonly loading = signal(true);
  protected readonly error = signal<string | null>(null);
  protected readonly searched = signal(false);
  protected readonly count = computed(() => this.hikes().length);

  constructor() {
    this.search();
  }

  protected selectDifficulty(value: Difficulty | null): void {
    this.difficulty.set(this.difficulty() === value ? null : value);
    this.search();
  }

  protected toggleMyLevel(): void {
    this.forMyLevel.set(!this.forMyLevel());
    this.search();
  }

  protected reset(): void {
    this.trailName = '';
    this.date = '';
    this.difficulty.set(null);
    this.forMyLevel.set(false);
    this.search();
  }

  protected search(): void {
    this.loading.set(true);
    this.error.set(null);
    this.searched.set(!!(this.trailName || this.date || this.difficulty() || this.forMyLevel()));
    const criteria = { trailName: this.trailName, date: this.date, difficulty: this.difficulty() };
    // « À mon niveau » : commande listHikesForSkillLevel, puis mêmes critères appliqués à la liste.
    const request = this.forMyLevel() ? this.api.recommendedHikes() : this.api.searchHikes(criteria);
    request.subscribe({
      next: (hikes) => {
        this.hikes.set(this.forMyLevel() ? hikes.filter((h) => this.matches(h)) : hikes);
        this.loading.set(false);
      },
      error: (e) => {
        this.error.set(errorMessage(e));
        this.loading.set(false);
      },
    });
  }

  private matches(h: HikeSummary): boolean {
    const name = this.trailName.trim().toLowerCase();
    return (
      (!name || h.trailName.toLowerCase().includes(name)) &&
      (!this.date || h.startDateTime.startsWith(this.date)) &&
      (!this.difficulty() || h.difficulty === this.difficulty())
    );
  }
}
