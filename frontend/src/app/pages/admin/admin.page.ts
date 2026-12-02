import { DatePipe } from '@angular/common';
import { Component, inject, signal, viewChild } from '@angular/core';
import { Observable } from 'rxjs';
import { FormsModule } from '@angular/forms';
import { ApiService } from '../../core/api.service';
import {
  DIFFICULTIES,
  MEMBERSHIP_STATUSES,
  difficultyLabel,
  errorMessage,
  hikeStatusLabel,
  membershipLabel,
  skillLabel,
} from '../../core/labels';
import { Difficulty, HikerProfile, MembershipStatus, Trail, TrailUsageReport } from '../../core/models';
import { ManagedHikesComponent } from '../../shared/managed-hikes.component';

type Tab = 'hikers' | 'hikes' | 'report';

/**
 * Administration : Mettre à jour un randonneur (adhésion, certification), Annuler une randonnée,
 * déclenchement manuel de l'ordonnanceur et Générer un rapport d'utilisation des sentiers.
 */
@Component({
  selector: 'app-admin-page',
  imports: [DatePipe, FormsModule, ManagedHikesComponent],
  templateUrl: './admin.page.html',
  styles: `
    .stats { display: grid; grid-template-columns: repeat(auto-fit, minmax(180px, 1fr)); gap: 1rem; margin: 1.5rem 0; }
    .stat { background: var(--card-gradient); border-radius: var(--radius); padding: 1.2rem; }
    .stat strong { display: block; font-size: 2.2rem; line-height: 1; }
    .stat span { font-size: .75rem; letter-spacing: .08em; text-transform: uppercase; color: #dfe2ff; }
    .report-form { display: grid; grid-template-columns: 2fr 1fr 1fr auto; gap: 1rem; align-items: end; }
    .scheduler { display: flex; flex-wrap: wrap; gap: 1rem; align-items: center; justify-content: space-between; }
    @media (max-width: 800px) { .report-form { grid-template-columns: 1fr; } }
  `,
})
export class AdminPage {
  private readonly api = inject(ApiService);
  private readonly managed = viewChild(ManagedHikesComponent);

  protected readonly tab = signal<Tab>('hikers');
  protected readonly busy = signal(false);
  protected readonly error = signal<string | null>(null);
  protected readonly success = signal<string | null>(null);

  protected readonly difficulties = DIFFICULTIES;
  protected readonly statuses = MEMBERSHIP_STATUSES;
  protected readonly difficulty = difficultyLabel;
  protected readonly membership = membershipLabel;
  protected readonly skill = skillLabel;
  protected readonly hikeStatus = hikeStatusLabel;

  // Randonneurs
  protected readonly hikers = signal<HikerProfile[]>([]);
  protected readonly certifying = signal<HikerProfile | null>(null);
  protected certification = { certificateNumber: '', issueDate: '', expiryDate: '', organizerLevel: 'EASY' as Difficulty };

  // Rapport
  protected readonly trails = signal<Trail[]>([]);
  protected readonly report = signal<TrailUsageReport | null>(null);
  protected reportTrailId = '';
  protected reportStart = '';
  protected reportEnd = '';

  constructor() {
    this.loadHikers();
    const today = new Date();
    this.reportStart = this.iso(new Date(today.getFullYear(), today.getMonth() - 3, 1));
    this.reportEnd = this.iso(new Date(today.getFullYear(), today.getMonth() + 3, 0));
    this.api.reportTrails().subscribe({ next: (t) => this.trails.set(t) });
  }

  protected show(tab: Tab): void {
    this.tab.set(tab);
    this.error.set(null);
    this.success.set(null);
  }

  // ------------------------------------------------------------------ randonneurs

  private loadHikers(): void {
    this.api.hikers().subscribe({ next: (h) => this.hikers.set(h), error: (e) => this.error.set(errorMessage(e)) });
  }

  protected changeStatus(hiker: HikerProfile, status: MembershipStatus): void {
    this.run(this.api.updateMembershipStatus(hiker.hikerId, status), `Adhésion de ${hiker.firstName} ${hiker.lastName} : ${membershipLabel[status]}.`, () =>
      this.loadHikers(),
    );
  }

  protected openCertification(hiker: HikerProfile): void {
    const today = new Date();
    this.certification = {
      certificateNumber: hiker.leaderCertification?.certificateNumber ?? '',
      issueDate: hiker.leaderCertification?.issueDate ?? this.iso(today),
      expiryDate: hiker.leaderCertification?.expiryDate ?? this.iso(new Date(today.getFullYear() + 2, today.getMonth(), today.getDate())),
      organizerLevel: hiker.leaderCertification?.organizerLevel ?? 'EASY',
    };
    this.certifying.set(hiker);
  }

  protected saveCertification(): void {
    const hiker = this.certifying();
    if (!hiker) return;
    this.run(this.api.recordCertification(hiker.hikerId, this.certification), `${hiker.firstName} ${hiker.lastName} est maintenant organisateur.`, () => {
      this.certifying.set(null);
      this.loadHikers();
    });
  }

  // ------------------------------------------------------------------ ordonnanceur

  protected closeDueHikes(): void {
    this.busy.set(true);
    this.api.closeDueHikes().subscribe({
      next: ({ count }) => this.done(`${count} randonnée(s) fermée(s) : leur date limite d'inscription est atteinte.`),
      error: (e) => this.fail(e),
    });
  }

  protected sendDueReminders(): void {
    this.busy.set(true);
    this.api.sendDueReminders().subscribe({
      next: ({ count }) => this.done(`Rappels envoyés pour ${count} randonnée(s) prévue(s) demain.`),
      error: (e) => this.fail(e),
    });
  }

  // ------------------------------------------------------------------ rapport

  protected generateReport(): void {
    if (!this.reportTrailId) {
      this.error.set('Choisissez un sentier.');
      return;
    }
    this.busy.set(true);
    this.error.set(null);
    this.report.set(null);
    this.api.trailUsageReport(this.reportTrailId, this.reportStart, this.reportEnd).subscribe({
      next: (r) => {
        this.report.set(r);
        this.busy.set(false);
      },
      error: (e) => this.fail(e),
    });
  }

  // ------------------------------------------------------------------ utilitaires

  private run(request: Observable<void>, message: string, after: () => void): void {
    this.busy.set(true);
    this.error.set(null);
    this.success.set(null);
    request.subscribe({
      next: () => {
        this.done(message);
        after();
      },
      error: (e) => this.fail(e),
    });
  }

  private done(message: string): void {
    this.success.set(message);
    this.busy.set(false);
    this.managed()?.reload();
  }

  private fail(error: unknown): void {
    this.error.set(errorMessage(error));
    this.busy.set(false);
  }

  private iso(date: Date): string {
    const pad = (n: number) => String(n).padStart(2, '0');
    return `${date.getFullYear()}-${pad(date.getMonth() + 1)}-${pad(date.getDate())}`;
  }
}
