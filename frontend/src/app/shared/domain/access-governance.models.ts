export type UserRole = 'LEARNER' | 'ADMIN';

export interface AdminUser {
  id: number;
  email: string;
  fullName: string;
  role: UserRole;
  version: number;
  targetJobId: number | null;
}

export interface AdminUserPage {
  content: AdminUser[];
  page: number;
  size: number;
  totalElements: number;
  totalPages: number;
  last: boolean;
}

export interface UpdateUserRoleRequest {
  role: UserRole;
  expectedVersion: number;
}

export interface AdminAuditLog {
  id: number;
  action: 'USER_ROLE_CHANGED';
  administratorId: number;
  administratorFullName: string;
  administratorEmail: string;
  targetUserId: number;
  targetUserFullName: string;
  targetUserEmail: string;
  previousRole: UserRole;
  newRole: UserRole;
  occurredAt: string;
}

export interface AdminAuditLogPage {
  content: AdminAuditLog[];
  page: number;
  size: number;
  totalElements: number;
  totalPages: number;
  last: boolean;
}
