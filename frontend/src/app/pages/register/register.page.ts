import { Component, computed, inject, signal } from '@angular/core';
import { toSignal } from '@angular/core/rxjs-interop';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { ApiService } from '../../core/api.service';
import { SKILL_LEVELS, errorMessage, skillLabel } from '../../core/labels';
import { SkillLevel } from '../../core/models';

/** Cas d'utilisation Enregistrer un randonneur (code d'invitation, décharge, tuteur légal si mineur). */
@Component({
  selector: 'app-register-page',
  imports: [ReactiveFormsModule, RouterLink],
  templateUrl: './register.page.html',
  styles: `
    .waiver { background: var(--surface-2); border-radius: var(--radius); padding: 1rem 1.2rem; font-size: .85rem; color: var(--text-muted); }
    h2 { font-size: 1rem; text-transform: uppercase; letter-spacing: .06em; margin-top: 1rem; }
  `,
})
export class RegisterPage {
  private readonly api = inject(ApiService);
  private readonly router = inject(Router);
  private readonly fb = inject(FormBuilder).nonNullable;

  protected readonly skillLevels = SKILL_LEVELS;
  protected readonly skillLabel = skillLabel;
  protected readonly busy = signal(false);
  protected readonly error = signal<string | null>(null);

  protected readonly form = this.fb.group({
    invitationCode: ['', Validators.required],
    email: ['', [Validators.required, Validators.email]],
    password: ['', [Validators.required, Validators.minLength(8)]],
    firstName: ['', Validators.required],
    lastName: ['', Validators.required],
    phoneNumber: ['', Validators.required],
    homeAddress: ['', Validators.required],
    dateOfBirth: ['', Validators.required],
    emergencyName: ['', Validators.required],
    emergencyPhone: ['', Validators.required],
    skillLevel: ['BEGINNER' as SkillLevel, Validators.required],
    legalGuardianName: [''],
    waiverAccepted: [false, Validators.requiredTrue],
  });

  private readonly birthDate = toSignal(this.form.controls.dateOfBirth.valueChanges, { initialValue: '' });

  /** Un mineur doit fournir le nom de son tuteur légal, qui accepte la décharge. */
  protected readonly isMinor = computed(() => {
    const value = this.birthDate();
    if (!value) return false;
    const birth = new Date(value + 'T00:00:00');
    const adult = new Date(birth.getFullYear() + 18, birth.getMonth(), birth.getDate());
    return adult > new Date();
  });

  protected submit(): void {
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      this.error.set('Veuillez remplir tous les champs obligatoires et accepter la décharge.');
      return;
    }
    const v = this.form.getRawValue();
    this.busy.set(true);
    this.error.set(null);
    this.api
      .register({
        invitationCode: v.invitationCode,
        email: v.email,
        password: v.password,
        firstName: v.firstName,
        lastName: v.lastName,
        phoneNumber: v.phoneNumber,
        homeAddress: v.homeAddress,
        dateOfBirth: v.dateOfBirth,
        emergencyContact: { name: v.emergencyName, phoneNumber: v.emergencyPhone },
        skillLevel: v.skillLevel,
        waiverAccepted: v.waiverAccepted,
        legalGuardianName: this.isMinor() ? v.legalGuardianName : null,
      })
      .subscribe({
        next: () => this.router.navigate(['/connexion'], { queryParams: { retour: '/' }, state: { registered: true } }),
        error: (e) => {
          this.error.set(errorMessage(e));
          this.busy.set(false);
        },
      });
  }
}
