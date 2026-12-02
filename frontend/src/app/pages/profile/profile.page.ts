import { DatePipe } from '@angular/common';
import { Component, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { ApiService } from '../../core/api.service';
import { AuthService } from '../../core/auth.service';
import { SKILL_LEVELS, difficultyLabel, errorMessage, membershipLabel, skillLabel } from '../../core/labels';
import { HikerProfile, SkillLevel } from '../../core/models';

/** Cas d'utilisation Mettre à jour un randonneur (ses propres informations). */
@Component({
  selector: 'app-profile-page',
  imports: [ReactiveFormsModule, DatePipe],
  template: `
    <div class="container page">
      <p class="eyebrow">Mon espace</p>
      <h1 class="page-title">Mon <span class="highlight">profil</span></h1>

      @if (profile(); as p) {
        <div class="facts">
          <div class="fact"><span class="fact-label">Courriel</span><span class="fact-value">{{ p.email }}</span></div>
          <div class="fact"><span class="fact-label">Date de naissance</span><span class="fact-value">{{ p.dateOfBirth | date: 'd MMMM y' }}</span></div>
          <div class="fact"><span class="fact-label">Adhésion</span><span class="chip chip-{{ p.membershipStatus }}">{{ membership[p.membershipStatus] }}</span></div>
          @if (p.leaderCertification; as c) {
            <div class="fact">
              <span class="fact-label">Chef de randonnée</span>
              <span class="fact-value">{{ c.certificateNumber }} · jusqu'à « {{ difficulty[c.organizerLevel] }} » · expire le {{ c.expiryDate | date: 'd MMM y' }}</span>
            </div>
          }
        </div>
      }

      <form class="panel" [formGroup]="form" (ngSubmit)="save()">
        @if (success()) {
          <div class="alert alert-success" role="status">{{ success() }}</div>
        }
        @if (error()) {
          <div class="alert alert-error" role="alert">{{ error() }}</div>
        }
        <div class="form-grid">
          <div class="field"><label for="first">Prénom</label><input id="first" class="input" formControlName="firstName" /></div>
          <div class="field"><label for="last">Nom</label><input id="last" class="input" formControlName="lastName" /></div>
          <div class="field"><label for="phone">Téléphone</label><input id="phone" class="input" formControlName="phoneNumber" /></div>
          <div class="field">
            <label for="skill">Niveau d'habileté</label>
            <select id="skill" class="input" formControlName="skillLevel">
              @for (s of skillLevels; track s) {
                <option [value]="s">{{ skillLabel[s] }}</option>
              }
            </select>
          </div>
          <div class="field full"><label for="address">Adresse</label><input id="address" class="input" formControlName="homeAddress" /></div>
          <div class="field"><label for="ecName">Personne-ressource en cas d'urgence</label><input id="ecName" class="input" formControlName="emergencyName" /></div>
          <div class="field"><label for="ecPhone">Téléphone d'urgence</label><input id="ecPhone" class="input" formControlName="emergencyPhone" /></div>
        </div>
        <p class="hint">Le courriel est votre identifiant unique et ne peut pas être modifié.</p>
        <div class="actions"><button class="btn btn-primary" type="submit" [disabled]="busy()">Enregistrer</button></div>
      </form>
    </div>
  `,
})
export class ProfilePage {
  private readonly api = inject(ApiService);
  private readonly auth = inject(AuthService);
  private readonly fb = inject(FormBuilder).nonNullable;

  protected readonly skillLevels = SKILL_LEVELS;
  protected readonly skillLabel = skillLabel;
  protected readonly membership = membershipLabel;
  protected readonly difficulty = difficultyLabel;
  protected readonly profile = signal<HikerProfile | null>(null);
  protected readonly busy = signal(false);
  protected readonly error = signal<string | null>(null);
  protected readonly success = signal<string | null>(null);

  protected readonly form = this.fb.group({
    firstName: ['', Validators.required],
    lastName: ['', Validators.required],
    phoneNumber: ['', Validators.required],
    homeAddress: ['', Validators.required],
    emergencyName: ['', Validators.required],
    emergencyPhone: ['', Validators.required],
    skillLevel: ['BEGINNER' as SkillLevel],
  });

  constructor() {
    this.api.profile().subscribe({
      next: (p) => {
        this.profile.set(p);
        this.form.setValue({
          firstName: p.firstName,
          lastName: p.lastName,
          phoneNumber: p.phoneNumber,
          homeAddress: p.homeAddress,
          emergencyName: p.emergencyContact.name,
          emergencyPhone: p.emergencyContact.phoneNumber,
          skillLevel: p.skillLevel,
        });
      },
      error: (e) => this.error.set(errorMessage(e)),
    });
  }

  protected save(): void {
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      this.error.set('Informations incomplètes.');
      return;
    }
    const v = this.form.getRawValue();
    this.busy.set(true);
    this.error.set(null);
    this.success.set(null);
    this.api
      .updateProfile({
        firstName: v.firstName,
        lastName: v.lastName,
        phoneNumber: v.phoneNumber,
        homeAddress: v.homeAddress,
        emergencyContact: { name: v.emergencyName, phoneNumber: v.emergencyPhone },
        skillLevel: v.skillLevel,
      })
      .subscribe({
        next: () => {
          this.success.set('Vos informations sont enregistrées.');
          this.busy.set(false);
          this.auth.restore();
        },
        error: (e) => {
          this.error.set(errorMessage(e));
          this.busy.set(false);
        },
      });
  }
}
