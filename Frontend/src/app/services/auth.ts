import { Injectable } from '@angular/core';
import { BehaviorSubject, Observable, catchError, map, of, tap, finalize, share } from 'rxjs';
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

  login(email: string, password: string, selectedRole: UserRole, rememberMe: boolean): Observable<AuthUser> {
    return this.apiService.login({ email, password,  selectedRole, rememberMe }).pipe(
      tap((response) => this.setSession(response.accessToken, response.user)),
      map((response) => response.user)
    );
  }

  private refreshRequest$: Observable<AuthUser | null> | null = null;

  refreshSession(): Observable<AuthUser | null> {
    if (!this.refreshRequest$) {
      this.refreshRequest$ = this.apiService.refresh().pipe(
        tap((response) => this.setSession(response.accessToken, response.user)),
        map((response) => response.user),
        catchError(() => {
          this.clearSession();
          return of(null);
        }),
        finalize(() => this.refreshRequest$ = null),
        share()
      );
    }
    return this.refreshRequest$;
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

  changePassword(currentPassword: string, newPassword: string): Observable<any> {
    return this.apiService.changePassword({ currentPassword, newPassword });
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
