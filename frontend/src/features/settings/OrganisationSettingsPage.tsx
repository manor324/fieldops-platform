import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { Trash2 } from 'lucide-react';
import { useEffect, useState, type FormEvent } from 'react';
import { ApiClientError, apiFetch } from '../../api/client';
import type { AuditEvent, Category, Organisation, WorkOrderPriority } from '../../api/types';
import { useAuth } from '../../app/AuthContext';
import { ConfirmDialog } from '../../components/ConfirmDialog';
import { AlertBanner, ErrorState, LoadingState } from '../../components/States';

const PRIORITIES: WorkOrderPriority[] = ['LOW', 'MEDIUM', 'HIGH', 'URGENT'];

export function OrganisationSettingsPage() {
  const { refreshUser } = useAuth();
  const queryClient = useQueryClient();

  const orgQuery = useQuery({
    queryKey: ['organisation-current'],
    queryFn: () => apiFetch<Organisation>('/api/organisations/current'),
  });

  const categoriesQuery = useQuery({
    queryKey: ['categories-all'],
    queryFn: () => apiFetch<Category[]>('/api/categories?includeInactive=true'),
  });

  const auditQuery = useQuery({
    queryKey: ['audit-events'],
    queryFn: () => apiFetch<AuditEvent[]>('/api/audit?limit=25'),
  });

  const [name, setName] = useState('');
  const [defaultPriority, setDefaultPriority] = useState<WorkOrderPriority>('MEDIUM');
  const [defaultDueDays, setDefaultDueDays] = useState(7);

  const [catName, setCatName] = useState('');
  const [catDesc, setCatDesc] = useState('');
  const [feedback, setFeedback] = useState<{ variant: 'success' | 'error'; message: string } | null>(
    null,
  );
  const [pendingDeleteCat, setPendingDeleteCat] = useState<Category | null>(null);

  useEffect(() => {
    if (orgQuery.data) {
      setName(orgQuery.data.name);
      setDefaultPriority(orgQuery.data.defaultPriority);
      setDefaultDueDays(orgQuery.data.defaultDueDays);
    }
  }, [orgQuery.data]);

  const updateOrgMutation = useMutation({
    mutationFn: () =>
      apiFetch<Organisation>('/api/organisations/current', {
        method: 'PATCH',
        body: JSON.stringify({ name, defaultPriority, defaultDueDays }),
      }),
    onSuccess: async () => {
      setFeedback({ variant: 'success', message: 'Organisation settings saved.' });
      await refreshUser();
      void queryClient.invalidateQueries({ queryKey: ['organisation-current'] });
      void queryClient.invalidateQueries({ queryKey: ['audit-events'] });
    },
    onError: (err) => {
      setFeedback({
        variant: 'error',
        message: err instanceof ApiClientError ? err.message : 'Failed to save settings.',
      });
    },
  });

  const createCategoryMutation = useMutation({
    mutationFn: () =>
      apiFetch<Category>('/api/categories', {
        method: 'POST',
        body: JSON.stringify({ name: catName, description: catDesc || null }),
      }),
    onSuccess: () => {
      setCatName('');
      setCatDesc('');
      setFeedback({ variant: 'success', message: 'Category created.' });
      void queryClient.invalidateQueries({ queryKey: ['categories-all'] });
      void queryClient.invalidateQueries({ queryKey: ['categories'] });
      void queryClient.invalidateQueries({ queryKey: ['audit-events'] });
    },
    onError: (err) => {
      setFeedback({
        variant: 'error',
        message: err instanceof ApiClientError ? err.message : 'Failed to create category.',
      });
    },
  });

  const toggleCategoryMutation = useMutation({
    mutationFn: (cat: Category) =>
      apiFetch<Category>(`/api/categories/${cat.id}`, {
        method: 'PATCH',
        body: JSON.stringify({ active: !cat.active }),
      }),
    onSuccess: () => {
      void queryClient.invalidateQueries({ queryKey: ['categories-all'] });
      void queryClient.invalidateQueries({ queryKey: ['categories'] });
    },
  });

  const deleteCategoryMutation = useMutation({
    mutationFn: (id: string) =>
      apiFetch<void>(`/api/categories/${id}`, {
        method: 'DELETE',
      }),
    onSuccess: () => {
      setPendingDeleteCat(null);
      setFeedback({ variant: 'success', message: 'Category deleted.' });
      void queryClient.invalidateQueries({ queryKey: ['categories-all'] });
      void queryClient.invalidateQueries({ queryKey: ['categories'] });
    },
    onError: (err) => {
      setPendingDeleteCat(null);
      setFeedback({
        variant: 'error',
        message:
          err instanceof ApiClientError
            ? err.message
            : 'Cannot delete category (it may be referenced by existing work orders).',
      });
    },
  });

  if (orgQuery.isLoading || categoriesQuery.isLoading) {
    return <LoadingState label="Loading organisation settings..." />;
  }
  if (orgQuery.isError) {
    return (
      <ErrorState
        message={orgQuery.error instanceof Error ? orgQuery.error.message : 'Failed to load settings.'}
      />
    );
  }

  const handleSaveOrg = (e: FormEvent) => {
    e.preventDefault();
    setFeedback(null);
    updateOrgMutation.mutate();
  };

  const handleAddCategory = (e: FormEvent) => {
    e.preventDefault();
    setFeedback(null);
    createCategoryMutation.mutate();
  };

  return (
    <div className="space-y-6">
      <div>
        <h1 className="text-xl font-semibold text-slate-900">Organisation Settings</h1>
        <p className="text-sm text-slate-600">
          Configure organisation defaults, work-order categories, and review audit history.
        </p>
      </div>

      {feedback && <AlertBanner variant={feedback.variant} message={feedback.message} />}

      <form
        onSubmit={handleSaveOrg}
        className="space-y-4 rounded-lg border border-slate-200 bg-white p-5 shadow-sm"
      >
        <h2 className="text-sm font-semibold text-slate-900">General &amp; Work Order Defaults</h2>
        <div className="grid grid-cols-1 gap-4 sm:grid-cols-3">
          <div>
            <label htmlFor="org-name" className="block text-sm font-medium text-slate-700">
              Organisation name
            </label>
            <input
              id="org-name"
              type="text"
              required
              value={name}
              onChange={(e) => setName(e.target.value)}
              className="mt-1 w-full rounded-md border border-slate-300 px-3 py-2 text-sm"
            />
          </div>
          <div>
            <label htmlFor="default-priority" className="block text-sm font-medium text-slate-700">
              Default priority
            </label>
            <select
              id="default-priority"
              value={defaultPriority}
              onChange={(e) => setDefaultPriority(e.target.value as WorkOrderPriority)}
              className="mt-1 w-full rounded-md border border-slate-300 px-3 py-2 text-sm"
            >
              {PRIORITIES.map((p) => (
                <option key={p} value={p}>
                  {p}
                </option>
              ))}
            </select>
          </div>
          <div>
            <label htmlFor="default-due" className="block text-sm font-medium text-slate-700">
              Default due days
            </label>
            <input
              id="default-due"
              type="number"
              min={1}
              max={365}
              value={defaultDueDays}
              onChange={(e) => setDefaultDueDays(Number(e.target.value))}
              className="mt-1 w-full rounded-md border border-slate-300 px-3 py-2 text-sm"
            />
          </div>
        </div>
        <div className="flex justify-end">
          <button
            type="submit"
            disabled={updateOrgMutation.isPending}
            className="rounded-md bg-slate-900 px-4 py-2 text-sm font-medium text-white hover:bg-slate-800 disabled:opacity-50"
          >
            {updateOrgMutation.isPending ? 'Saving...' : 'Save Settings'}
          </button>
        </div>
      </form>

      {/* Categories */}
      <section className="rounded-lg border border-slate-200 bg-white p-5 shadow-sm space-y-4">
        <h2 className="text-sm font-semibold text-slate-900">Work Order Categories</h2>

        <form onSubmit={handleAddCategory} className="grid grid-cols-1 gap-3 sm:grid-cols-3">
          <input
            type="text"
            required
            value={catName}
            onChange={(e) => setCatName(e.target.value)}
            placeholder="Category name (e.g. Security)"
            className="rounded-md border border-slate-300 px-3 py-2 text-sm"
          />
          <input
            type="text"
            value={catDesc}
            onChange={(e) => setCatDesc(e.target.value)}
            placeholder="Optional description"
            className="rounded-md border border-slate-300 px-3 py-2 text-sm"
          />
          <button
            type="submit"
            disabled={createCategoryMutation.isPending}
            className="rounded-md bg-slate-900 px-4 py-2 text-sm font-medium text-white hover:bg-slate-800 disabled:opacity-50"
          >
            {createCategoryMutation.isPending ? 'Adding...' : 'Add Category'}
          </button>
        </form>

        <ul className="divide-y divide-slate-100">
          {categoriesQuery.data?.map((cat) => (
            <li key={cat.id} className="flex items-center justify-between gap-3 py-2.5 text-sm">
              <div>
                <span className={`font-medium ${cat.active ? 'text-slate-900' : 'text-slate-400 line-through'}`}>
                  {cat.name}
                </span>
                {cat.description && <p className="text-xs text-slate-500">{cat.description}</p>}
              </div>
              <div className="flex items-center gap-2">
                <button
                  type="button"
                  onClick={() => toggleCategoryMutation.mutate(cat)}
                  className="rounded border border-slate-300 px-2.5 py-1 text-xs font-medium text-slate-700 hover:bg-slate-50"
                >
                  {cat.active ? 'Disable' : 'Enable'}
                </button>
                <button
                  type="button"
                  onClick={() => setPendingDeleteCat(cat)}
                  aria-label={`Delete ${cat.name}`}
                  className="rounded border border-red-200 p-1.5 text-red-600 hover:bg-red-50"
                >
                  <Trash2 className="h-3.5 w-3.5" />
                </button>
              </div>
            </li>
          ))}
        </ul>
      </section>

      {/* Audit History */}
      <section className="rounded-lg border border-slate-200 bg-white p-5 shadow-sm">
        <h2 className="text-sm font-semibold text-slate-900">Organisation Audit Log</h2>
        <ul className="mt-3 divide-y divide-slate-100 text-sm">
          {auditQuery.data?.map((ev) => (
            <li key={ev.id} className="flex items-center justify-between gap-3 py-2">
              <div>
                <span className="font-medium text-slate-900">{ev.summary}</span>
                <span className="ml-2 text-xs text-slate-500">({ev.actorName})</span>
              </div>
              <span className="text-xs text-slate-400">
                {new Date(ev.createdAt).toLocaleString()}
              </span>
            </li>
          ))}
        </ul>
      </section>

      <ConfirmDialog
        open={pendingDeleteCat !== null}
        title="Delete Category?"
        message={`Delete "${pendingDeleteCat?.name}"? Categories referenced by existing work orders cannot be deleted and should be disabled instead.`}
        confirmLabel="Delete"
        destructive
        pending={deleteCategoryMutation.isPending}
        onCancel={() => setPendingDeleteCat(null)}
        onConfirm={() => pendingDeleteCat && deleteCategoryMutation.mutate(pendingDeleteCat.id)}
      />
    </div>
  );
}
