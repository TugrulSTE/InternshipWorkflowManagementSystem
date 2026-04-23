import { Injectable } from '@angular/core';
import { BehaviorSubject, Observable, catchError, map, of, tap } from 'rxjs';
import { ApiService } from './api';
import { AuthUser, UserRole } from './auth.types';

@Injectable({
  providedIn: 'root'
})
export class AuthService {
  private accessToken: string | null = null;
  private currentUserSource = new BehaviorSubject<AuthUser | null>(null);

  currentUser$ = this.currentUserSource.asObservable();

  constructor(private apiService: ApiService) {}

  get currentUser(): AuthUser | null {
    return this.currentUserSource.value;
  }

  getAccessToken(): string | null {
    return this.accessToken;
  }

  login(email: string, password: string, rememberMe: boolean): Observable<AuthUser> {
    const dummyRole: UserRole = 'STUDENT';
    return this.apiService.login({ email, password,  selectedRole: dummyRole, rememberMe }).pipe(
      tap((response) => this.setSession(response.accessToken, response.user)),
      map((response) => response.user)
    );
  }

  refreshSession(): Observable<AuthUser | null> {
    return this.apiService.refresh().pipe(
      tap((response) => this.setSession(response.accessToken, response.user)),
      map((response) => response.user),
      catchError(() => {
        this.clearSession();
        return of(null);
      })
    );
  }

  ensureAuthenticated(): Observable<boolean> {
    if (this.currentUser && this.accessToken) {
      return of(true);
    }
    return this.refreshSession().pipe(map((user) => !!user));
  }

  hasAnyRole(roles: UserRole[]): boolean {
    const user = this.currentUser;
    return !!user && roles.includes(user.role);
  }

  logout(): Observable<void> {
    return this.apiService.logout().pipe(
      tap(() => this.clearSession()),
      map(() => undefined),
      catchError(() => {
        this.clearSession();
        return of(undefined);
      })
    );
  }

  redirectPathForRole(role: UserRole): string {
    switch (role) {
      case 'STUDENT':
        return '/home';
      case 'COORDINATOR':
        return '/coordinator-home';
      case 'ADMIN':
        return '/admin';
      default:
        return '/home';
    }
  }

  private setSession(accessToken: string, user: AuthUser) {
    this.accessToken = accessToken;
    this.currentUserSource.next(user);
  }

  private clearSession() {
    this.accessToken = null;
    this.currentUserSource.next(null);
  }
}
