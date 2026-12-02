import { Difficulty, HikeStatus, MembershipStatus, SignUpStatus, SkillLevel } from './models';

export const DIFFICULTIES: Difficulty[] = ['EASY', 'MODERATE', 'DIFFICULT', 'VERY_DIFFICULT'];
export const SKILL_LEVELS: SkillLevel[] = ['BEGINNER', 'INTERMEDIATE', 'ADVANCED', 'EXPERT'];
export const MEMBERSHIP_STATUSES: MembershipStatus[] = ['ACTIVE', 'SUSPENDED', 'EXPIRED'];

export const difficultyLabel: Record<Difficulty, string> = {
  EASY: 'Facile',
  MODERATE: 'Modéré',
  DIFFICULT: 'Difficile',
  VERY_DIFFICULT: 'Très difficile',
};

export const skillLabel: Record<SkillLevel, string> = {
  BEGINNER: 'Débutant',
  INTERMEDIATE: 'Intermédiaire',
  ADVANCED: 'Avancé',
  EXPERT: 'Expert',
};

export const hikeStatusLabel: Record<HikeStatus, string> = {
  OPEN: 'Ouverte',
  FULL: 'Complète',
  CLOSED: 'Fermée',
  CANCELLED: 'Annulée',
  COMPLETED: 'Terminée',
};

export const signUpStatusLabel: Record<SignUpStatus, string> = {
  CONFIRMED: 'Confirmée',
  WAITLISTED: "En liste d'attente",
  CANCELLED: 'Annulée',
};

export const membershipLabel: Record<MembershipStatus, string> = {
  ACTIVE: 'Active',
  SUSPENDED: 'Suspendue',
  EXPIRED: 'Expirée',
};

/** « PT2H30M » → « 2 h 30 ». */
export function formatDuration(iso: string): string {
  const match = /PT(?:(\d+)H)?(?:(\d+)M)?/.exec(iso ?? '');
  if (!match) return iso;
  const hours = Number(match[1] ?? 0);
  const minutes = Number(match[2] ?? 0);
  if (hours && minutes) return `${hours} h ${String(minutes).padStart(2, '0')}`;
  if (hours) return `${hours} h`;
  return `${minutes} min`;
}

/** Saison « MM-JJ » → « 1er mai au 30 nov. ». */
export function formatSeason(start: string, end: string): string {
  if (start === '01-01' && end === '12-31') return "Toute l'année";
  const months = ['janv.', 'févr.', 'mars', 'avr.', 'mai', 'juin', 'juil.', 'août', 'sept.', 'oct.', 'nov.', 'déc.'];
  const fmt = (md: string) => {
    const [m, d] = md.split('-').map(Number);
    return `${d === 1 ? '1er' : d} ${months[m - 1]}`;
  };
  return `Du ${fmt(start)} au ${fmt(end)}`;
}

/** Message d'erreur lisible à partir d'une réponse de l'API. */
export function errorMessage(error: unknown, fallback = 'Une erreur est survenue. Veuillez réessayer.'): string {
  const e = error as { status?: number; error?: { message?: string } };
  const message = e?.error?.message;
  if (message) return message.charAt(0).toUpperCase() + message.slice(1) + '.';
  if (e?.status === 0) return 'Le serveur est injoignable.';
  if (e?.status === 401) return 'Votre session a expiré. Veuillez vous reconnecter.';
  if (e?.status === 403) return "Vous n'avez pas l'autorisation d'effectuer cette action.";
  return fallback;
}
