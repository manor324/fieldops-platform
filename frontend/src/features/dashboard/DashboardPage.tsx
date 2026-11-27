import { useQuery } from '@tanstack/react-query';
import {
  AlertTriangle,
  CheckCircle2,
  ClipboardList,
  Clock,
  FolderOpen,
  Plus,
  UserCheck,
  Wrench,
} from 'lucide-react';
import { Link } from 'react-router-dom';
import { apiFetch } from '../../api/client';
import type { DashboardSummary } from '../../api/types';
import { ErrorState, LoadingState } from '../../components/States';

export function DashboardPage() {
  const { data, isLoading, isError, error, refetch } = useQuery({
    queryKey: ['dashboard-summary'],
    queryFn: () => apiFetch<DashboardSummary>('/api/dashboard/summary'),
  });

  if (isLoading) return <LoadingState label="Loading dashboard metrics..." />;
  if (isError) {
    return (
      <ErrorState
        message={error instanceof Error ? error.message : 'Failed to load dashboard.'}
        onRetry={() => void refetch()}
      />
    );
  }
  if (!data) return null;

  const stats = [
    {
      label: 'Total Work Orders',
      value: data.totalWorkOrders,
      icon: ClipboardList,
      href: '/work-orders',
      accent: 'text-slate-700',
    },
    {
      label: 'Open',
      value: data.openWorkOrders,
      icon: FolderOpen,
      href: '/work-orders?status=OPEN',
      accent: 'text-sky-700',
    },
    {
      label: 'Assigned',
      value: data.assignedWorkOrders,
      icon: UserCheck,
      href: '/work-orders?status=ASSIGNED',
      accent: 'text-indigo-700',
    },
    {
      label: 'In Progress',
      value: data.inProgressWorkOrders,
      icon: Wrench,
      href: '/work-orders?status=IN_PROGRESS',
      accent: 'text-amber-700',
    },
    {
      label: 'Completed',
      value: data.completedWorkOrders,
      icon: CheckCircle2,
      href: '/work-orders?status=COMPLETED',
      accent: 'text-emerald-700',
    },
    {
      label: 'Overdue',
      value: data.overdueWorkOrders,
      icon: AlertTriangle,
      href: '/work-orders',
      accent: data.overdueWorkOrders > 0 ? 'text-red-700' : 'text-slate-700',
    },
  ];

  return (
    <div className="space-y-6">
      <div className="flex flex-col gap-3 sm:flex-row sm:items-center sm:justify-between">
        <div>
          <h1 className="text-xl font-semibold text-slate-900">Operational Dashboard</h1>
          <p className="text-sm text-slate-600">
            Live work order metrics and recent activity for your organisation.
          </p>
        </div>
        <Link
          to="/work-orders/new"
          className="inline-flex items-center justify-center gap-1.5 rounded-md bg-slate-900 px-3.5 py-2 text-sm font-medium text-white hover:bg-slate-800"
        >
          <Plus className="h-4 w-4" />
          <span>New Work Order</span>
        </Link>
      </div>

      <div className="grid grid-cols-2 gap-4 md:grid-cols-3 lg:grid-cols-6">
        {stats.map((stat) => {
          const Icon = stat.icon;
          return (
            <Link
              key={stat.label}
              to={stat.href}
              className="rounded-lg border border-slate-200 bg-white p-4 shadow-sm transition hover:border-slate-300"
            >
              <div className="flex items-center justify-between">
                <span className="text-xs font-medium text-slate-500">{stat.label}</span>
                <Icon className={`h-4 w-4 ${stat.accent}`} />
              </div>
              <div className={`mt-2 text-2xl font-semibold ${stat.accent}`}>{stat.value}</div>
            </Link>
          );
        })}
      </div>

      <div className="rounded-lg border border-slate-200 bg-white shadow-sm">
        <div className="flex items-center justify-between border-b border-slate-200 px-4 py-3">
          <h2 className="text-sm font-semibold text-slate-900">Recent Activity</h2>
          <Link to="/work-orders" className="text-xs font-medium text-sky-700 hover:underline">
            View all work orders
          </Link>
        </div>
        {data.recentActivities.length === 0 ? (
          <div className="p-6 text-center text-sm text-slate-500">No activity recorded yet.</div>
        ) : (
          <ul className="divide-y divide-slate-100">
            {data.recentActivities.map((event) => (
              <li key={event.id} className="flex items-start justify-between gap-4 px-4 py-3 text-sm">
                <div className="min-w-0">
                  <p className="font-medium text-slate-900">{event.summary}</p>
                  <p className="mt-0.5 text-xs text-slate-500">
                    {event.actorName}
                    {event.workOrderTitle && event.workOrderId && (
                      <>
                        {' · '}
                        <Link
                          to={`/work-orders/${event.workOrderId}`}
                          className="text-sky-700 hover:underline"
                        >
                          {event.workOrderTitle}
                        </Link>
                      </>
                    )}
                  </p>
                </div>
                <span className="flex shrink-0 items-center gap-1 text-xs text-slate-400">
                  <Clock className="h-3 w-3" />
                  {new Date(event.createdAt).toLocaleString()}
                </span>
              </li>
            ))}
          </ul>
        )}
      </div>
    </div>
  );
}
