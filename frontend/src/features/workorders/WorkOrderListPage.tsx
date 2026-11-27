import { useQuery } from '@tanstack/react-query';
import { ChevronLeft, ChevronRight, Plus, Search } from 'lucide-react';
import { useState } from 'react';
import { Link, useSearchParams } from 'react-router-dom';
import { apiFetch } from '../../api/client';
import type {
  Category,
  Member,
  PagedResponse,
  WorkOrder,
  WorkOrderPriority,
  WorkOrderStatus,
} from '../../api/types';
import { useAuth } from '../../app/AuthContext';
import { PriorityBadge, StatusBadge } from '../../components/Badges';
import { EmptyState, ErrorState, LoadingState } from '../../components/States';

const STATUSES: WorkOrderStatus[] = [
  'OPEN',
  'ASSIGNED',
  'IN_PROGRESS',
  'BLOCKED',
  'COMPLETED',
  'CANCELLED',
];

const PRIORITIES: WorkOrderPriority[] = ['LOW', 'MEDIUM', 'HIGH', 'URGENT'];

export function WorkOrderListPage() {
  const { user } = useAuth();
  const [searchParams, setSearchParams] = useSearchParams();

  const [search, setSearch] = useState(searchParams.get('search') || '');
  const status = (searchParams.get('status') as WorkOrderStatus | null) || '';
  const priority = (searchParams.get('priority') as WorkOrderPriority | null) || '';
  const categoryId = searchParams.get('categoryId') || '';
  const assignedToId = searchParams.get('assignedToId') || '';
  const sortBy = searchParams.get('sortBy') || 'createdAt';
  const sortDir = searchParams.get('sortDir') || 'desc';
  const page = Number(searchParams.get('page') || '0');

  const canCreate = user?.role === 'ADMIN' || user?.role === 'MANAGER';

  const updateParam = (key: string, value: string) => {
    const next = new URLSearchParams(searchParams);
    if (value) next.set(key, value);
    else next.delete(key);
    if (key !== 'page') next.set('page', '0');
    setSearchParams(next);
  };

  const categoriesQuery = useQuery({
    queryKey: ['categories'],
    queryFn: () => apiFetch<Category[]>('/api/categories'),
  });

  const membersQuery = useQuery({
    queryKey: ['members'],
    queryFn: () => apiFetch<Member[]>('/api/organisations/current/members'),
    enabled: canCreate,
  });

  const queryString = new URLSearchParams({
    page: String(page),
    size: '10',
    sortBy,
    sortDir,
    ...(status ? { status } : {}),
    ...(priority ? { priority } : {}),
    ...(categoryId ? { categoryId } : {}),
    ...(assignedToId ? { assignedToId } : {}),
    ...(searchParams.get('search') ? { search: searchParams.get('search')! } : {}),
  }).toString();

  const { data, isLoading, isError, error, refetch } = useQuery({
    queryKey: ['work-orders', queryString],
    queryFn: () => apiFetch<PagedResponse<WorkOrder>>(`/api/work-orders?${queryString}`),
  });

  return (
    <div className="space-y-5">
      <div className="flex flex-col gap-3 sm:flex-row sm:items-center sm:justify-between">
        <div>
          <h1 className="text-xl font-semibold text-slate-900">
            {user?.role === 'STAFF' ? 'My Assigned Work Orders' : 'Work Orders'}
          </h1>
          <p className="text-sm text-slate-600">
            {user?.role === 'STAFF'
              ? 'View and update your assigned maintenance tasks.'
              : 'Search, filter, assign, and track operational work orders.'}
          </p>
        </div>
        {canCreate && (
          <Link
            to="/work-orders/new"
            className="inline-flex items-center justify-center gap-1.5 rounded-md bg-slate-900 px-3.5 py-2 text-sm font-medium text-white hover:bg-slate-800"
          >
            <Plus className="h-4 w-4" />
            <span>Create Work Order</span>
          </Link>
        )}
      </div>

      {/* Filters */}
      <div className="rounded-lg border border-slate-200 bg-white p-4 shadow-sm">
        <div className="grid grid-cols-1 gap-3 sm:grid-cols-2 lg:grid-cols-5">
          <form
            onSubmit={(e) => {
              e.preventDefault();
              updateParam('search', search);
            }}
            className="relative sm:col-span-2 lg:col-span-2"
          >
            <Search className="pointer-events-none absolute left-3 top-2.5 h-4 w-4 text-slate-400" />
            <input
              type="text"
              value={search}
              onChange={(e) => setSearch(e.target.value)}
              placeholder="Search title, location, description..."
              className="w-full rounded-md border border-slate-300 py-1.5 pl-9 pr-3 text-sm focus:border-sky-500 focus:outline-none focus:ring-1 focus:ring-sky-500"
            />
          </form>

          <select
            aria-label="Filter by status"
            value={status}
            onChange={(e) => updateParam('status', e.target.value)}
            className="rounded-md border border-slate-300 px-2.5 py-1.5 text-sm"
          >
            <option value="">All statuses</option>
            {STATUSES.map((s) => (
              <option key={s} value={s}>
                {s.replace('_', ' ')}
              </option>
            ))}
          </select>

          <select
            aria-label="Filter by priority"
            value={priority}
            onChange={(e) => updateParam('priority', e.target.value)}
            className="rounded-md border border-slate-300 px-2.5 py-1.5 text-sm"
          >
            <option value="">All priorities</option>
            {PRIORITIES.map((p) => (
              <option key={p} value={p}>
                {p}
              </option>
            ))}
          </select>

          <select
            aria-label="Filter by category"
            value={categoryId}
            onChange={(e) => updateParam('categoryId', e.target.value)}
            className="rounded-md border border-slate-300 px-2.5 py-1.5 text-sm"
          >
            <option value="">All categories</option>
            {categoriesQuery.data?.map((c) => (
              <option key={c.id} value={c.id}>
                {c.name}
              </option>
            ))}
          </select>
        </div>

        <div className="mt-3 flex flex-wrap items-center justify-between gap-2 border-t border-slate-100 pt-3 text-xs text-slate-600">
          <div className="flex flex-wrap items-center gap-2">
            {canCreate && (
              <select
                aria-label="Filter by assignee"
                value={assignedToId}
                onChange={(e) => updateParam('assignedToId', e.target.value)}
                className="rounded border border-slate-300 px-2 py-1 text-xs"
              >
                <option value="">All assignees</option>
                {membersQuery.data?.map((m) => (
                  <option key={m.membershipId} value={m.membershipId}>
                    {m.fullName} ({m.role})
                  </option>
                ))}
              </select>
            )}
            <select
              aria-label="Sort by"
              value={`${sortBy}:${sortDir}`}
              onChange={(e) => {
                const [sb, sd] = e.target.value.split(':');
                const next = new URLSearchParams(searchParams);
                next.set('sortBy', sb);
                next.set('sortDir', sd);
                next.set('page', '0');
                setSearchParams(next);
              }}
              className="rounded border border-slate-300 px-2 py-1 text-xs"
            >
              <option value="createdAt:desc">Newest first</option>
              <option value="createdAt:asc">Oldest first</option>
              <option value="dueDate:asc">Due date (earliest)</option>
              <option value="priority:desc">Priority (high to low)</option>
            </select>
          </div>
          {data && (
            <span>
              Showing {data.items.length} of {data.totalElements} work orders
            </span>
          )}
        </div>
      </div>

      {isLoading && <LoadingState label="Loading work orders..." />}
      {isError && (
        <ErrorState
          message={error instanceof Error ? error.message : 'Failed to load work orders.'}
          onRetry={() => void refetch()}
        />
      )}

      {data && data.items.length === 0 && (
        <EmptyState
          title="No work orders found"
          description="Try adjusting your filters or create a new work order."
        />
      )}

      {data && data.items.length > 0 && (
        <>
          {/* Desktop table */}
          <div className="hidden overflow-hidden rounded-lg border border-slate-200 bg-white shadow-sm md:block">
            <table className="min-w-full divide-y divide-slate-200 text-sm">
              <thead className="bg-slate-50 text-left text-xs font-medium uppercase tracking-wider text-slate-500">
                <tr>
                  <th className="px-4 py-3">Work Order</th>
                  <th className="px-4 py-3">Category</th>
                  <th className="px-4 py-3">Priority</th>
                  <th className="px-4 py-3">Status</th>
                  <th className="px-4 py-3">Assignee</th>
                  <th className="px-4 py-3">Due Date</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-slate-100">
                {data.items.map((wo) => (
                  <tr key={wo.id} className="hover:bg-slate-50">
                    <td className="px-4 py-3">
                      <Link
                        to={`/work-orders/${wo.id}`}
                        className="font-medium text-slate-900 hover:text-sky-700"
                      >
                        {wo.title}
                      </Link>
                      <div className="text-xs text-slate-500">{wo.location}</div>
                    </td>
                    <td className="px-4 py-3 text-slate-600">{wo.categoryName}</td>
                    <td className="px-4 py-3">
                      <PriorityBadge priority={wo.priority} />
                    </td>
                    <td className="px-4 py-3">
                      <StatusBadge status={wo.status} />
                    </td>
                    <td className="px-4 py-3 text-slate-600">
                      {wo.assignedToName || <span className="text-slate-400">Unassigned</span>}
                    </td>
                    <td className="px-4 py-3 text-slate-600">{wo.dueDate || '—'}</td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>

          {/* Mobile card list */}
          <div className="space-y-3 md:hidden">
            {data.items.map((wo) => (
              <Link
                key={wo.id}
                to={`/work-orders/${wo.id}`}
                className="block rounded-lg border border-slate-200 bg-white p-4 shadow-sm"
              >
                <div className="flex items-start justify-between gap-2">
                  <div className="font-medium text-slate-900">{wo.title}</div>
                  <StatusBadge status={wo.status} />
                </div>
                <div className="mt-1 text-xs text-slate-500">
                  {wo.location} · {wo.categoryName}
                </div>
                <div className="mt-3 flex items-center justify-between text-xs">
                  <PriorityBadge priority={wo.priority} />
                  <span className="text-slate-600">
                    {wo.assignedToName || 'Unassigned'} · Due {wo.dueDate || '—'}
                  </span>
                </div>
              </Link>
            ))}
          </div>

          {/* Pagination */}
          <div className="flex items-center justify-between">
            <button
              type="button"
              disabled={!data.hasPrevious}
              onClick={() => updateParam('page', String(page - 1))}
              className="inline-flex items-center gap-1 rounded-md border border-slate-300 bg-white px-3 py-1.5 text-sm font-medium text-slate-700 disabled:opacity-40"
            >
              <ChevronLeft className="h-4 w-4" />
              <span>Previous</span>
            </button>
            <span className="text-xs text-slate-600">
              Page {data.page + 1} of {Math.max(1, data.totalPages)}
            </span>
            <button
              type="button"
              disabled={!data.hasNext}
              onClick={() => updateParam('page', String(page + 1))}
              className="inline-flex items-center gap-1 rounded-md border border-slate-300 bg-white px-3 py-1.5 text-sm font-medium text-slate-700 disabled:opacity-40"
            >
              <span>Next</span>
              <ChevronRight className="h-4 w-4" />
            </button>
          </div>
        </>
      )}
    </div>
  );
}
