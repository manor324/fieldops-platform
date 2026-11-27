export type Role = 'ADMIN' | 'MANAGER' | 'STAFF';

export type WorkOrderPriority = 'LOW' | 'MEDIUM' | 'HIGH' | 'URGENT';

export type WorkOrderStatus =
  | 'OPEN'
  | 'ASSIGNED'
  | 'IN_PROGRESS'
  | 'BLOCKED'
  | 'COMPLETED'
  | 'CANCELLED';

export interface AuthUser {
  userId: string;
  membershipId: string;
  organisationId: string;
  organisationName: string;
  email: string;
  fullName: string;
  role: Role;
}

export interface ApiFieldViolation {
  field: string;
  message: string;
}

export interface ApiErrorBody {
  timestamp: string;
  status: number;
  error: string;
  message: string;
  path: string;
  fieldErrors: ApiFieldViolation[];
}

export interface PagedResponse<T> {
  items: T[];
  page: number;
  size: number;
  totalElements: number;
  totalPages: number;
  hasNext: boolean;
  hasPrevious: boolean;
}

export interface Category {
  id: string;
  name: string;
  description: string | null;
  active: boolean;
  createdAt: string;
  updatedAt: string;
}

export interface Organisation {
  id: string;
  name: string;
  defaultPriority: WorkOrderPriority;
  defaultDueDays: number;
  createdAt: string;
  updatedAt: string;
}

export interface Member {
  membershipId: string;
  userId: string;
  email: string;
  fullName: string;
  role: Role;
  active: boolean;
  createdAt: string;
}

export interface WorkOrder {
  id: string;
  title: string;
  description: string;
  categoryId: string;
  categoryName: string;
  priority: WorkOrderPriority;
  status: WorkOrderStatus;
  location: string;
  dueDate: string | null;
  createdByMembershipId: string;
  createdByName: string;
  assignedToMembershipId: string | null;
  assignedToName: string | null;
  version: number;
  createdAt: string;
  updatedAt: string;
  allowedTransitions: WorkOrderStatus[];
}

export interface WorkOrderComment {
  id: string;
  authorMembershipId: string;
  authorName: string;
  body: string;
  createdAt: string;
}

export interface AuditEvent {
  id: string;
  workOrderId: string | null;
  workOrderTitle: string | null;
  actorMembershipId: string;
  actorName: string;
  actionType: string;
  summary: string;
  detailsJson: string | null;
  createdAt: string;
}

export interface DashboardSummary {
  totalWorkOrders: number;
  openWorkOrders: number;
  assignedWorkOrders: number;
  inProgressWorkOrders: number;
  blockedWorkOrders: number;
  completedWorkOrders: number;
  cancelledWorkOrders: number;
  overdueWorkOrders: number;
  recentActivities: AuditEvent[];
}
