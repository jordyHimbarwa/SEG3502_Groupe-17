import { DatePipe } from '@angular/common';
import { Component, input } from '@angular/core';
import { RouterLink } from '@angular/router';
import { difficultyLabel, formatDuration, hikeStatusLabel } from '../core/labels';
import { HikeSummary } from '../core/models';

@Component({
  selector: 'app-hike-card',
  imports: [RouterLink, DatePipe],
  template: `
    @let h = hike();
    <article class="card">
      <div class="card-top">
        <div class="date-badge">
          <strong>{{ h.startDateTime | date: 'd' }}</strong>
          <span>{{ h.startDateTime | date: 'MMM' }}</span>
        </div>
        <div>
          <p class="eyebrow">{{ h.trailName }}</p>
          <h3>{{ h.title }}</h3>
        </div>
      </div>
      <div class="card-body">
        <div class="chips">
          <span class="chip chip-{{ h.difficulty }}">{{ difficulty[h.difficulty] }}</span>
          @if (h.status !== 'OPEN') {
            <span class="chip chip-{{ h.status }}">{{ status[h.status] }}</span>
          }
        </div>
        <ul class="meta">
          <li><span>🕘</span> {{ h.startDateTime | date: "EEEE d MMMM 'à' HH:mm" }}</li>
          <li><span>⏱</span> Durée prévue : {{ duration(h.expectedDuration) }}</li>
          <li><span>🧭</span> Organisée par {{ h.organizerName }}</li>
          <li><span>📅</span> Inscription jusqu'au {{ h.signUpDeadline | date: 'd MMMM' }}</li>
        </ul>
        <div class="card-footer">
          <span class="spots" [class.none]="h.remainingSpots === 0">
            @if (h.remainingSpots > 0) {
              <strong>{{ h.remainingSpots }}</strong> place{{ h.remainingSpots > 1 ? 's' : '' }} restante{{ h.remainingSpots > 1 ? 's' : '' }}
            } @else {
              Complète · liste d'attente
            }
          </span>
          <a class="btn btn-primary btn-sm" [routerLink]="['/randonnees', h.hikeId]">Voir les détails</a>
        </div>
      </div>
    </article>
  `,
  styles: `
    .card { background: var(--surface); border: 1px solid var(--border); border-radius: var(--radius-lg); overflow: hidden;
      box-shadow: var(--shadow); display: flex; flex-direction: column; height: 100%; transition: transform .2s ease; }
    .card:hover { transform: translateY(-3px); }
    .card-top { background: var(--card-gradient); padding: 1.1rem 1.25rem; display: flex; gap: 1rem; align-items: center; }
    .card-top h3 { font-size: 1.08rem; margin: 0; }
    .card-top .eyebrow { color: #c8fff0; margin: 0 0 .2rem; }
    .date-badge { flex: none; width: 58px; height: 62px; border-radius: 14px; background: rgba(7, 9, 35, .55);
      display: flex; flex-direction: column; align-items: center; justify-content: center; line-height: 1; }
    .date-badge strong { font-size: 1.45rem; }
    .date-badge span { font-size: .7rem; text-transform: uppercase; letter-spacing: .1em; color: var(--accent); margin-top: .2rem; }
    .card-body { padding: 1.1rem 1.25rem 1.25rem; display: flex; flex-direction: column; flex: 1; }
    .chips { display: flex; gap: .5rem; margin-bottom: .75rem; }
    .meta { list-style: none; margin: 0 0 1rem; padding: 0; color: var(--text-muted); font-size: .88rem; display: grid; gap: .3rem; }
    .meta span { display: inline-block; width: 1.4rem; }
    .card-footer { margin-top: auto; display: flex; justify-content: space-between; align-items: center; gap: .75rem; }
    .spots { font-size: .85rem; color: var(--accent); }
    .spots.none { color: var(--warning); }
  `,
})
export class HikeCardComponent {
  readonly hike = input.required<HikeSummary>();
  protected readonly difficulty = difficultyLabel;
  protected readonly status = hikeStatusLabel;
  protected readonly duration = formatDuration;
}
