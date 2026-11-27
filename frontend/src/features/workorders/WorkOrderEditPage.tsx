import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { ArrowLeft } from 'lucide-react';
import { useEffect, useState, type FormEvent } from 'react';
import { Link, useNavigate, useParams } from 'react-router-dom';
import { ApiClientError, apiFetch } from '../../api/client';
import type { Category, WorkOrder, WorkOrderPriority } from '../../api/types';
import { AlertBanner, ErrorState, LoadingState } from '../../components/States';

const PRIORITIES: WorkOrderPriority[] = ['LOW', 'MEDIUM', 'HIGH', 'URGENT'];

export function WorkOrderEditPage() {
  const { id } = useParams<{ id: string }>();
  const navigate = useNavigate();
  const queryClient = useQueryClient();

  const workOrderQuery = useQuery({
    queryKey: ['work-order', id],
    queryFn: () => apiFetch<WorkOrder>(`/api/work-orders/${id}`),
    enabled: Boolean(id),
  });

  const categoriesQuery = useQuery({
    queryKey: ['categories'],
    queryFn: () => apiFetch<Category[]>('/api/categories'),
  });

  const [title, setTitle] = useState('');
  const [description, setDescription] = useState('');
  const [categoryId, setCategoryId] = useState('');
  const [priority, setPriority] = useState<WorkOrderPriority>('MEDIUM');
  const [location, setLocation] = useState('');
  const [dueDate, setDueDate] = useState('');
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    if (workOrderQuery.data) {
      const wo = workOrderQuery.data;
      setTitle(wo.title);
      setDescription(wo.description);
      setCategoryId(wo.categoryId);
      setPriority(wo.priority);
      setLocation(wo.location);
      setDueDate(wo.dueDate || '');
    }
  }, [workOrderQuery.data]);

  const updateMutation = useMutation({
    mutationFn: (payload: Record<string, unknown>) =>
      apiFetch<WorkOrder>(`/api/work-orders/${id}`, {
        method: 'PATCH',
        body: JSON.stringify(payload),
      }),
    onSuccess: () => {
      void queryClient.invalidateQueries({ queryKey: ['work-order', id] });
      void queryClient.invalidateQueries({ queryKey: ['work-orders'] });
      navigate(`/work-orders/${id}`);
    },
    onError: (err) => {
      setError(err instanceof ApiClientError ? err.message : 'Failed to update work order.');
    },
  });

  if (workOrderQuery.isLoading || categoriesQuery.isLoading) {
    return <LoadingState label="Loading work order..." />;
  }
  if (workOrderQuery.isError) {
    return (
      <ErrorState
        message={
          workOrderQuery.error instanceof Error
            ? workOrderQuery.error.message
            : 'Unable to load work order.'
        }
      />
    );
  }

  const handleSubmit = (e: FormEvent) => {
    e.preventDefault();
    setError(null);
    updateMutation.mutate({
      title,
      description,
      categoryId,
      priority,
      location,
      dueDate: dueDate || null,
    });
  };

  return (
    <div className="mx-auto max-w-2xl space-y-5">
      <div>
        <Link
          to={`/work-orders/${id}`}
          className="inline-flex items-center gap-1 text-xs font-medium text-slate-600 hover:text-slate-900"
        >
          <ArrowLeft className="h-3.5 w-3.5" />
          <span>Back to work order</span>
        </Link>
        <h1 className="mt-2 text-xl font-semibold text-slate-900">Edit Work Order</h1>
      </div>

      <form
        onSubmit={handleSubmit}
        className="space-y-4 rounded-lg border border-slate-200 bg-white p-6 shadow-sm"
      >
        {error && <AlertBanner variant="error" message={error} />}

        <div>
          <label htmlFor="edit-title" className="block text-sm font-medium text-slate-700">
            Title
          </label>
          <input
            id="edit-title"
            type="text"
            required
            value={title}
            onChange={(e) => setTitle(e.target.value)}
            className="mt-1 w-full rounded-md border border-slate-300 px-3 py-2 text-sm"
          />
        </div>

        <div>
          <label htmlFor="edit-description" className="block text-sm font-medium text-slate-700">
            Description
          </label>
          <textarea
            id="edit-description"
            rows={4}
            required
            value={description}
            onChange={(e) => setDescription(e.target.value)}
            className="mt-1 w-full rounded-md border border-slate-300 px-3 py-2 text-sm"
          />
        </div>

        <div className="grid grid-cols-1 gap-4 sm:grid-cols-2">
          <div>
            <label htmlFor="edit-category" className="block text-sm font-medium text-slate-700">
              Category
            </label>
            <select
              id="edit-category"
              value={categoryId}
              onChange={(e) => setCategoryId(e.target.value)}
              className="mt-1 w-full rounded-md border border-slate-300 px-3 py-2 text-sm"
            >
              {categoriesQuery.data?.map((c) => (
                <option key={c.id} value={c.id}>
                  {c.name}
                </option>
              ))}
            </select>
          </div>

          <div>
            <label htmlFor="edit-priority" className="block text-sm font-medium text-slate-700">
              Priority
            </label>
            <select
              id="edit-priority"
              value={priority}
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
            <label htmlFor="edit-location" className="block text-sm font-medium text-slate-700">
              Location / Site
            </label>
            <input
              id="edit-location"
              type="text"
              required
              value={location}
              onChange={(e) => setLocation(e.target.value)}
              className="mt-1 w-full rounded-md border border-slate-300 px-3 py-2 text-sm"
            />
          </div>

          <div>
            <label htmlFor="edit-dueDate" className="block text-sm font-medium text-slate-700">
              Due date
            </label>
            <input
              id="edit-dueDate"
              type="date"
              value={dueDate}
              onChange={(e) => setDueDate(e.target.value)}
              className="mt-1 w-full rounded-md border border-slate-300 px-3 py-2 text-sm"
            />
          </div>
        </div>

        <div className="flex justify-end gap-2 pt-2">
          <Link
            to={`/work-orders/${id}`}
            className="rounded-md border border-slate-300 bg-white px-4 py-2 text-sm font-medium text-slate-700 hover:bg-slate-50"
          >
            Cancel
          </Link>
          <button
            type="submit"
            disabled={updateMutation.isPending}
            className="rounded-md bg-slate-900 px-4 py-2 text-sm font-medium text-white hover:bg-slate-800 disabled:opacity-50"
          >
            {updateMutation.isPending ? 'Saving...' : 'Save Changes'}
          </button>
        </div>
      </form>
    </div>
  );
}
