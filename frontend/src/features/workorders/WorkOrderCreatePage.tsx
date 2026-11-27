import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { ArrowLeft } from 'lucide-react';
import { useState, type FormEvent } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { ApiClientError, apiFetch } from '../../api/client';
import type { Category, Member, Organisation, WorkOrder, WorkOrderPriority } from '../../api/types';
import { AlertBanner, LoadingState } from '../../components/States';

const PRIORITIES: WorkOrderPriority[] = ['LOW', 'MEDIUM', 'HIGH', 'URGENT'];

export function WorkOrderCreatePage() {
  const navigate = useNavigate();
  const queryClient = useQueryClient();

  const orgQuery = useQuery({
    queryKey: ['organisation-current'],
    queryFn: () => apiFetch<Organisation>('/api/organisations/current'),
  });

  const categoriesQuery = useQuery({
    queryKey: ['categories'],
    queryFn: () => apiFetch<Category[]>('/api/categories'),
  });

  const membersQuery = useQuery({
    queryKey: ['members'],
    queryFn: () => apiFetch<Member[]>('/api/organisations/current/members'),
  });

  const [title, setTitle] = useState('');
  const [description, setDescription] = useState('');
  const [categoryId, setCategoryId] = useState('');
  const [priority, setPriority] = useState<WorkOrderPriority | ''>('');
  const [location, setLocation] = useState('');
  const [dueDate, setDueDate] = useState('');
  const [assignedToMembershipId, setAssignedToMembershipId] = useState('');
  const [error, setError] = useState<string | null>(null);
  const [fieldErrors, setFieldErrors] = useState<Record<string, string>>({});

  const createMutation = useMutation({
    mutationFn: (payload: Record<string, unknown>) =>
      apiFetch<WorkOrder>('/api/work-orders', {
        method: 'POST',
        body: JSON.stringify(payload),
      }),
    onSuccess: (created) => {
      void queryClient.invalidateQueries({ queryKey: ['work-orders'] });
      void queryClient.invalidateQueries({ queryKey: ['dashboard-summary'] });
      navigate(`/work-orders/${created.id}`);
    },
    onError: (err) => {
      if (err instanceof ApiClientError) {
        setError(err.message);
        setFieldErrors(err.fieldErrors);
      } else {
        setError('Failed to create work order.');
      }
    },
  });

  if (categoriesQuery.isLoading || orgQuery.isLoading) {
    return <LoadingState label="Loading form options..." />;
  }

  const effectiveCategoryId = categoryId || categoriesQuery.data?.[0]?.id || '';
  const effectivePriority = priority || orgQuery.data?.defaultPriority || 'MEDIUM';

  const handleSubmit = (e: FormEvent) => {
    e.preventDefault();
    setError(null);
    setFieldErrors({});
    createMutation.mutate({
      title,
      description,
      categoryId: effectiveCategoryId,
      priority: effectivePriority,
      location,
      dueDate: dueDate || null,
      assignedToMembershipId: assignedToMembershipId || null,
    });
  };

  return (
    <div className="mx-auto max-w-2xl space-y-5">
      <div>
        <Link
          to="/work-orders"
          className="inline-flex items-center gap-1 text-xs font-medium text-slate-600 hover:text-slate-900"
        >
          <ArrowLeft className="h-3.5 w-3.5" />
          <span>Back to work orders</span>
        </Link>
        <h1 className="mt-2 text-xl font-semibold text-slate-900">Create Work Order</h1>
      </div>

      <form
        onSubmit={handleSubmit}
        noValidate
        className="space-y-4 rounded-lg border border-slate-200 bg-white p-6 shadow-sm"
      >
        {error && <AlertBanner variant="error" message={error} />}

        <div>
          <label htmlFor="title" className="block text-sm font-medium text-slate-700">
            Title
          </label>
          <input
            id="title"
            type="text"
            required
            value={title}
            onChange={(e) => setTitle(e.target.value)}
            placeholder="e.g. Rooftop HVAC Filter Replacement"
            className="mt-1 w-full rounded-md border border-slate-300 px-3 py-2 text-sm"
          />
          {fieldErrors.title && <p className="mt-1 text-xs text-red-600">{fieldErrors.title}</p>}
        </div>

        <div>
          <label htmlFor="description" className="block text-sm font-medium text-slate-700">
            Description
          </label>
          <textarea
            id="description"
            rows={4}
            required
            value={description}
            onChange={(e) => setDescription(e.target.value)}
            placeholder="Describe the maintenance requirement, equipment ID, or safety notes..."
            className="mt-1 w-full rounded-md border border-slate-300 px-3 py-2 text-sm"
          />
          {fieldErrors.description && (
            <p className="mt-1 text-xs text-red-600">{fieldErrors.description}</p>
          )}
        </div>

        <div className="grid grid-cols-1 gap-4 sm:grid-cols-2">
          <div>
            <label htmlFor="category" className="block text-sm font-medium text-slate-700">
              Category
            </label>
            <select
              id="category"
              value={effectiveCategoryId}
              onChange={(e) => setCategoryId(e.target.value)}
              className="mt-1 w-full rounded-md border border-slate-300 px-3 py-2 text-sm"
            >
              {categoriesQuery.data?.map((c) => (
                <option key={c.id} value={c.id}>
                  {c.name}
                </option>
              ))}
            </select>
            {fieldErrors.categoryId && (
              <p className="mt-1 text-xs text-red-600">{fieldErrors.categoryId}</p>
            )}
          </div>

          <div>
            <label htmlFor="priority" className="block text-sm font-medium text-slate-700">
              Priority
            </label>
            <select
              id="priority"
              value={effectivePriority}
              onChange={(e) => setPriority(e.target.value as WorkOrderPriority)}
              className="mt-1 w-full rounded-md border border-slate-300 px-3 py-2 text-sm"
            >
              {PRIORITIES.map((p) => (
                <option key={p} value={p}>
                  {p}
                </option>
              ))}
            </select>
          </div>
        </div>

        <div className="grid grid-cols-1 gap-4 sm:grid-cols-2">
          <div>
            <label htmlFor="location" className="block text-sm font-medium text-slate-700">
              Location / Site
            </label>
            <input
              id="location"
              type="text"
              required
              value={location}
              onChange={(e) => setLocation(e.target.value)}
              placeholder="Building A - Floor 2"
              className="mt-1 w-full rounded-md border border-slate-300 px-3 py-2 text-sm"
            />
            {fieldErrors.location && (
              <p className="mt-1 text-xs text-red-600">{fieldErrors.location}</p>
            )}
          </div>

          <div>
            <label htmlFor="dueDate" className="block text-sm font-medium text-slate-700">
              Due date (optional)
            </label>
            <input
              id="dueDate"
              type="date"
              value={dueDate}
              onChange={(e) => setDueDate(e.target.value)}
              className="mt-1 w-full rounded-md border border-slate-300 px-3 py-2 text-sm"
            />
          </div>
        </div>

        <div>
          <label htmlFor="assignee" className="block text-sm font-medium text-slate-700">
            Assign to employee (optional)
          </label>
          <select
            id="assignee"
            value={assignedToMembershipId}
            onChange={(e) => setAssignedToMembershipId(e.target.value)}
            className="mt-1 w-full rounded-md border border-slate-300 px-3 py-2 text-sm"
          >
            <option value="">Leave unassigned (OPEN)</option>
            {membersQuery.data
              ?.filter((m) => m.active)
              .map((m) => (
                <option key={m.membershipId} value={m.membershipId}>
                  {m.fullName} ({m.role})
                </option>
              ))}
          </select>
        </div>

        <div className="flex justify-end gap-2 pt-2">
          <Link
            to="/work-orders"
            className="rounded-md border border-slate-300 bg-white px-4 py-2 text-sm font-medium text-slate-700 hover:bg-slate-50"
          >
            Cancel
          </Link>
          <button
            type="submit"
            disabled={createMutation.isPending}
            className="rounded-md bg-slate-900 px-4 py-2 text-sm font-medium text-white hover:bg-slate-800 disabled:opacity-50"
          >
            {createMutation.isPending ? 'Creating...' : 'Create Work Order'}
          </button>
        </div>
      </form>
    </div>
  );
}
