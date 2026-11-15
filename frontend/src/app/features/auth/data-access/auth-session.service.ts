import { DOCUMENT } from '@angular/common';
import { Injectable, computed, inject, signal } from '@angular/core';
import { AuthResponse, UserResponse, UserRole } from './auth.models';

interface StoredSession {
  token: string;
  expiresAt: number;
  user: UserResponse;
}

const SESSION_STORAGE_KEY = 'skillgap.auth.session';

@Injectable({ providedIn: 'root' })
export class AuthSessionService {
  private readonly document = inject(DOCUMENT);
  private readonly sessionState = signal<StoredSession | null>(this.restoreSession());
  private expirationTimer: ReturnType<typeof setTimeout> | null = null;

  readonly user = computed(() => this.sessionState()?.user ?? null);
  readonly authenticated = computed(() => this.sessionState() !== null);
  readonly role = computed<UserRole | null>(() => this.sessionState()?.user.role ?? null);

  constructor() {
    const session = this.sessionState();
    if (session) {
      this.scheduleExpiration(session.expiresAt);
    }
  }

  start(response: AuthResponse): void {
    const session: StoredSession = {
      token: response.token,
      expiresAt: Date.now() + response.expiresInSeconds * 1000,
      user: response.user
    };
    this.storage().setItem(SESSION_STORAGE_KEY, JSON.stringify(session));
    this.sessionState.set(session);
    this.scheduleExpiration(session.expiresAt);
  }

  updateUser(user: UserResponse): void {
    const session = this.sessionState();
    if (!session) {
      return;
    }
    const updated: StoredSession = { ...session, user };
    this.storage().setItem(SESSION_STORAGE_KEY, JSON.stringify(updated));
    this.sessionState.set(updated);
  }

  end(): void {
    if (this.expirationTimer) {
      clearTimeout(this.expirationTimer);
      this.expirationTimer = null;
    }
    this.storage().removeItem(SESSION_STORAGE_KEY);
    this.sessionState.set(null);
  }

  token(): string | null {
    const session = this.sessionState();
    if (!session) {
      return null;
    }
    if (session.expiresAt <= Date.now()) {
      this.end();
      return null;
    }
    return session.token;
  }

  private restoreSession(): StoredSession | null {
    const serialized = this.storage().getItem(SESSION_STORAGE_KEY);
    if (!serialized) {
      return null;
    }
    try {
      const value: unknown = JSON.parse(serialized);
      if (!this.isStoredSession(value) || value.expiresAt <= Date.now()) {
        this.storage().removeItem(SESSION_STORAGE_KEY);
        return null;
      }
      return value;
    } catch (error: unknown) {
      this.storage().removeItem(SESSION_STORAGE_KEY);
      return null;
    }
  }

  private isStoredSession(value: unknown): value is StoredSession {
    if (typeof value !== 'object' || value === null) {
      return false;
    }
    const candidate = value as Record<string, unknown>;
    return (
      typeof candidate['token'] === 'string' &&
      typeof candidate['expiresAt'] === 'number' &&
      this.isUserResponse(candidate['user'])
    );
  }

  private isUserResponse(value: unknown): value is UserResponse {
    if (typeof value !== 'object' || value === null) {
      return false;
    }
    const candidate = value as Record<string, unknown>;
    return (
      typeof candidate['id'] === 'number' &&
      typeof candidate['email'] === 'string' &&
      typeof candidate['fullName'] === 'string' &&
      (candidate['role'] === 'LEARNER' || candidate['role'] === 'ADMIN') &&
      (candidate['targetJobId'] === null || typeof candidate['targetJobId'] === 'number')
    );
  }

  private scheduleExpiration(expiresAt: number): void {
    if (this.expirationTimer) {
      clearTimeout(this.expirationTimer);
    }
    const delay = Math.max(0, expiresAt - Date.now());
    this.expirationTimer = setTimeout(() => this.end(), delay);
  }

  private storage(): Storage {
    const storage = this.document.defaultView?.sessionStorage;
    if (!storage) {
      throw new Error('Session storage is unavailable.');
    }
    return storage;
  }
}
