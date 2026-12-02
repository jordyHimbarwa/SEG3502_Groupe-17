/** Types échangés avec l'API REST du back-end (DTO de la couche application). */

export type Difficulty = 'EASY' | 'MODERATE' | 'DIFFICULT' | 'VERY_DIFFICULT';
export type SkillLevel = 'BEGINNER' | 'INTERMEDIATE' | 'ADVANCED' | 'EXPERT';
export type HikeStatus = 'OPEN' | 'FULL' | 'CLOSED' | 'CANCELLED' | 'COMPLETED';
export type SignUpStatus = 'CONFIRMED' | 'WAITLISTED' | 'CANCELLED';
export type MembershipStatus = 'ACTIVE' | 'EXPIRED' | 'SUSPENDED';
export type UserRole = 'HIKER' | 'ORGANIZER' | 'ADMINISTRATOR';

export interface Coordinates {
  latitude: number;
  longitude: number;
}

export interface HikeSummary {
  hikeId: string;
  title: string;
  description: string;
  trailName: string;
  difficulty: Difficulty;
  startDateTime: string;
  /** Durée ISO-8601, p. ex. « PT2H30M ». */
  expectedDuration: string;
  signUpDeadline: string;
  organizerName: string;
  remainingSpots: number;
  status: HikeStatus;
  trailId: string;
  capacity: number;
  waitlistCount: number;
  meetingPoint: Coordinates | null;
}

export interface Trail {
  trailId: string;
  name: string;
  difficulty: Difficulty;
  seasonStart: string;
  seasonEnd: string;
  hikingAllowed: boolean;
  startPoint: string;
  startLocation: Coordinates | null;
  route: Coordinates[][];
}

export interface HikeDetails {
  summary: HikeSummary;
  trail: Trail | null;
  cancellationReason: string | null;
  mySignUpId: string | null;
  mySignUpStatus: SignUpStatus | null;
  myWaitlistPosition: number | null;
}

export interface SignUpResult {
  signUpId: string;
  status: SignUpStatus;
  waitlistPosition: number | null;
}

export interface MySignUp {
  signUpId: string;
  status: SignUpStatus;
  waitlistPosition: number | null;
  signedUpAt: string;
  cancellable: boolean;
  hike: HikeSummary;
}

export interface Session {
  userId: string;
  email: string;
  displayName: string;
  roles: UserRole[];
  skillLevel: SkillLevel | null;
  membershipStatus: MembershipStatus | null;
}

export interface EmergencyContact {
  name: string;
  phoneNumber: string;
}

export interface LeaderCertification {
  certificateNumber: string;
  issueDate: string;
  expiryDate: string;
  organizerLevel: Difficulty;
}

export interface HikerProfile {
  hikerId: string;
  email: string;
  firstName: string;
  lastName: string;
  phoneNumber: string;
  homeAddress: string;
  dateOfBirth: string;
  emergencyContact: EmergencyContact;
  skillLevel: SkillLevel;
  membershipStatus: MembershipStatus;
  legalGuardianName: string | null;
  leaderCertification: LeaderCertification | null;
}

export interface HikeUsage {
  hikeId: string;
  title: string;
  startDateTime: string;
  status: HikeStatus;
  participants: number;
}

export interface TrailUsageReport {
  trailId: string;
  trailName: string;
  startDate: string;
  endDate: string;
  hikeCount: number;
  participantCount: number;
  cancelledHikeCount: number;
  hikes: HikeUsage[];
}

export interface SearchCriteria {
  trailName?: string;
  date?: string;
  difficulty?: Difficulty | null;
}

export interface CreateHikeRequest {
  title: string;
  description: string;
  trailId: string;
  startDateTime: string;
  expectedDurationMinutes: number;
  signUpDeadline: string;
  capacity: number;
  meetingPoint: Coordinates | null;
}

export interface RegisterHikerRequest {
  invitationCode: string;
  email: string;
  password: string;
  firstName: string;
  lastName: string;
  phoneNumber: string;
  homeAddress: string;
  dateOfBirth: string;
  emergencyContact: EmergencyContact;
  skillLevel: SkillLevel;
  waiverAccepted: boolean;
  legalGuardianName: string | null;
}

export interface UpdateProfileRequest {
  firstName: string;
  lastName: string;
  phoneNumber: string;
  homeAddress: string;
  emergencyContact: EmergencyContact;
  skillLevel: SkillLevel;
}
