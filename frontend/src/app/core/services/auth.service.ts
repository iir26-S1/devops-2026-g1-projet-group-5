import { computed, Injectable, signal } from '@angular/core';

export interface DecodedTokenPayload {
  sub?: string;
  role?: string;
  roles?: string[];
  exp?: number;
}

@Injectable({
  providedIn: 'root',
})
export class AuthService {
  private readonly tokenSignal = signal<string | null>(this.readStorageToken());

  readonly token = this.tokenSignal.asReadonly();

  readonly isAuthenticated = computed(() => Boolean(this.tokenSignal()));

  readonly role = computed<string | null>(() => {
    const rawToken = this.tokenSignal();
    if (!rawToken) {
      return null;
    }
    return this.parseTokenRole(rawToken);
  });

  readonly isAdmin = computed(() => this.role() === 'ADMIN');

  setToken(token: string | null): void {
    if (token) {
      localStorage.setItem('auth_token', token);
    } else {
      localStorage.removeItem('auth_token');
      sessionStorage.removeItem('auth_token');
    }
    this.tokenSignal.set(token);
  }

  logout(): void {
    this.setToken(null);
  }

  private readStorageToken(): string | null {
    if (typeof window === 'undefined' || !window.localStorage) {
      return null;
    }
    return localStorage.getItem('auth_token') || sessionStorage.getItem('auth_token');
  }

  private parseTokenRole(token: string): string | null {
    const trimmed = token.trim();

    if (trimmed.startsWith('Basic ')) {
      try {
        const decoded = atob(trimmed.slice(6).trim());
        const username = decoded.split(':')[0].toLowerCase();
        if (username === 'admin') {
          return 'ADMIN';
        }
        if (username === 'learner') {
          return 'LEARNER';
        }
      } catch {
        return null;
      }
    }

    const jwtString = trimmed.startsWith('Bearer ') ? trimmed.slice(7).trim() : trimmed;
    const segments = jwtString.split('.');
    if (segments.length === 3) {
      try {
        const base64 = segments[1].replace(/-/g, '+').replace(/_/g, '/');
        const jsonPayload = decodeURIComponent(
          atob(base64)
            .split('')
            .map((char) => '%' + ('00' + char.charCodeAt(0).toString(16)).slice(-2))
            .join('')
        );
        const payload = JSON.parse(jsonPayload) as DecodedTokenPayload;

        if (payload.role) {
          return payload.role.replace('ROLE_', '');
        }
        if (Array.isArray(payload.roles)) {
          if (payload.roles.some((r) => r.toUpperCase().includes('ADMIN'))) {
            return 'ADMIN';
          }
          if (payload.roles.some((r) => r.toUpperCase().includes('LEARNER'))) {
            return 'LEARNER';
          }
        }
      } catch {
        return null;
      }
    }

    return null;
  }
}

