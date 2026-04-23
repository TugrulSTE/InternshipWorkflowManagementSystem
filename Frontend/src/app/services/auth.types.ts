export type UserRole = 'STUDENT' | 'COORDINATOR' | 'ADMIN';

export interface AuthUser {
  userId: number;
  email: string;
  firstName: string;
  lastName: string;
  role: UserRole;
  eligibleForInternship: boolean | null;
}

export interface LoginResponse {
  accessToken: string;
  expiresAt: string;
  user: AuthUser;
}
