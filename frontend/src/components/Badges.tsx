import type { Role, WorkOrderPriority, WorkOrderStatus } from '../api/types';

const STATUS_STYLES: Record<WorkOrderStatus, string> = {
  OPEN: 'bg-sky-50 text-sky-700 ring-sky-600/20',
  ASSIGNED: 'bg-indigo-50 text-indigo-700 ring-indigo-600/20',
  IN_PROGRESS: 'bg-amber-50 text-amber-800 ring-amber-600/20',
  BLOCKED: 'bg-rose-50 text-rose-700 ring-rose-600/20',
  COMPLETED: 'bg-emerald-50 text-emerald-700 ring-emerald-600/20',
  CANCELLED: 'bg-slate-100 text-slate-600 ring-slate-500/20',
};

const PRIORITY_STYLES: Record<WorkOrderPriority, string> = {
  LOW: 'bg-slate-100 text-slate-700 ring-slate-500/20',
  MEDIUM: 'bg-blue-50 text-blue-700 ring-blue-600/20',
  HIGH: 'bg-orange-50 text-orange-700 ring-orange-600/20',
  URGENT: 'bg-red-50 text-red-700 ring-red-600/20',
};

const ROLE_STYLES: Record<Role, string> = {
  ADMIN: 'bg-purple-50 text-purple-700 ring-purple-600/20',
  MANAGER: 'bg-blue-50 text-blue-700 ring-blue-600/20',
  STAFF: 'bg-slate-100 text-slate-700 ring-slate-500/20',
};

export function StatusBadge({ status }: { status: WorkOrderStatus }) {
  return (
    <span
      className={`inline-flex items-center rounded-md px-2 py-0.5 text-xs font-medium ring-1 ring-inset ${STATUS_STYLES[status]}`}
    >
      {status.replace('_', ' ')}
    </span>
  );
}

export function PriorityBadge({ priority }: { priority: WorkOrderPriority }) {
  return (
    <span
      className={`inline-flex items-center rounded-md px-2 py-0.5 text-xs font-medium ring-1 ring-inset ${PRIORITY_STYLES[priority]}`}
    >
      {priority}
    </span>
  );
}

export function RoleBadge({ role }: { role: Role }) {
  return (
    <span
      className={`inline-flex items-center rounded-md px-2 py-0.5 text-xs font-medium ring-1 ring-inset ${ROLE_STYLES[role]}`}
    >
      {role}
    </span>
  );
}
