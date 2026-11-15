export interface RegisterRequest {
  email: string;
  password: string;
  fullName: string;
}

export interface LoginRequest {
  email: string;
  password: string;
}

export interface TargetJobRequest {
  jobId: number;
}

export type UserRole = 'LEARNER' | 'ADMIN';

export interface UserResponse {
  id: number;
  email: string;
  fullName: string;
  role: UserRole;
  targetJobId: number | null;
}

export interface AuthResponse {
  token: string;
  tokenType: string;
  expiresInSeconds: number;
  user: UserResponse;
}

export interface ProblemDetail {
  type: string;
  title: string;
  status: number;
  detail: string;
  instance: string;
}
