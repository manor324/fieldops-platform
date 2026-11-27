import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { UserPlus } from 'lucide-react';
import { useState, type FormEvent } from 'react';
import { ApiClientError, apiFetch } from '../../api/client';
import type { Member, Role } from '../../api/types';
import { useAuth } from '../../app/AuthContext';
import { RoleBadge } from '../../components/Badges';
import { ConfirmDialog } from '../../components/ConfirmDialog';
import { AlertBanner, ErrorState, LoadingState } from '../../components/States';

const ROLES: Role[] = ['ADMIN', 'MANAGER', 'STAFF'];

export function MembersPage() {
  const { user } = useAuth();
  const queryClient = useQueryClient();

  const [fullName, setFullName] = useState('');
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [role, setRole] = useState<Role>('STAFF');
  const [feedback, setFeedback] = useState<{ variant: 'success' | 'error'; message: string } | null>(
    null,
  );
  const [confirmDeactivate, setConfirmDeactivate] = useState<Member | null>(null);

  const membersQuery = useQuery({
    queryKey: ['members'],
    queryFn: () => apiFetch<Member[]>('/api/organisations/current/members'),
  });

  const addMutation = useMutation({
    mutationFn: () =>
      apiFetch<Member>('/api/organisations/current/members', {
        method: 'POST',
        body: JSON.stringify({ fullName, email, password, role }),
      }),
    onSuccess: (created) => {
      setFullName('');
      setEmail('');
      setPassword('');
      setRole('STAFF');
      setFeedback({ variant: 'success', message: `Added ${created.fullName} to the organisation.` });
      void queryClient.invalidateQueries({ queryKey: ['members'] });
    },
    onError: (err) => {
      setFeedback({
        variant: 'error',
        message: err instanceof ApiClientError ? err.message : 'Failed to add member.',
      });
    },
  });

  const updateMutation = useMutation({
    mutationFn: ({
      memberId,
      payload,
    }: {
      memberId: string;
      payload: { role?: Role; active?: boolean };
    }) =>
      apiFetch<Member>(`/api/organisations/current/members/${memberId}`, {
        method: 'PATCH',
        body: JSON.stringify(payload),
      }),
    onSuccess: () => {
      setConfirmDeactivate(null);
      setFeedback({ variant: 'success', message: 'Member updated.' });
      void queryClient.invalidateQueries({ queryKey: ['members'] });
    },
    onError: (err) => {
      setConfirmDeactivate(null);
      setFeedback({
        variant: 'error',
        message: err instanceof ApiClientError ? err.message : 'Failed to update member.',
      });
    },
  });

  const handleAdd = (e: FormEvent) => {
    e.preventDefault();
    setFeedback(null);
    addMutation.mutate();
  };

  if (membersQuery.isLoading) return <LoadingState label="Loading organisation members..." />;
  if (membersQuery.isError) {
    return (
      <ErrorState
        message={membersQuery.error instanceof Error ? membersQuery.error.message : 'Failed to load members.'}
        onRetry={() => void membersQuery.refetch()}
      />
    );
  }

  return (
    <div className="space-y-6">
      <div>
        <h1 className="text-xl font-semibold text-slate-900">Organisation Members</h1>
        <p className="text-sm text-slate-600">
          Manage employees, roles, and access for {user?.organisationName}.
        </p>
      </div>

      {feedback && <AlertBanner variant={feedback.variant} message={feedback.message} />}

      <form
        onSubmit={handleAdd}
        className="rounded-lg border border-slate-200 bg-white p-5 shadow-sm"
      >
        <h2 className="flex items-center gap-1.5 text-sm font-semibold text-slate-900">
          <UserPlus className="h-4 w-4 text-slate-500" />
          <span>Add New Member</span>
        </h2>
        <div className="mt-4 grid grid-cols-1 gap-3 sm:grid-cols-2 lg:grid-cols-4">
          <input
            type="text"
            required
            value={fullName}
            onChange={(e) => setFullName(e.target.value)}
            placeholder="Full name"
            className="rounded-md border border-slate-300 px-3 py-2 text-sm"
          />
          <input
            type="email"
            required
            value={email}
            onChange={(e) => setEmail(e.target.value)}
            placeholder="Email address"
            className="rounded-md border border-slate-300 px-3 py-2 text-sm"
          />
          <input
            type="password"
            required
            minLength={8}
            value={password}
            onChange={(e) => setPassword(e.target.value)}
            placeholder="Temp password (min 8 chars)"
            className="rounded-md border border-slate-300 px-3 py-2 text-sm"
          />
          <div className="flex gap-2">
            <select
              aria-label="New member role"
              value={role}
              onChange={(e) => setRole(e.target.value as Role)}
              className="flex-1 rounded-md border border-slate-300 px-2.5 py-2 text-sm"
            >
              {ROLES.map((r) => (
                <option key={r} value={r}>
                  {r}
                </option>
              ))}
            </select>
            <button
              type="submit"
              disabled={addMutation.isPending}
              className="rounded-md bg-slate-900 px-4 py-2 text-sm font-medium text-white hover:bg-slate-800 disabled:opacity-50"
            >
              {addMutation.isPending ? 'Adding...' : 'Add'}
            </button>
          </div>
        </div>
      </form>

      <div className="overflow-hidden rounded-lg border border-slate-200 bg-white shadow-sm">
        <table className="min-w-full divide-y divide-slate-200 text-sm">
          <thead className="bg-slate-50 text-left text-xs font-medium uppercase tracking-wider text-slate-500">
            <tr>
              <th className="px-4 py-3">Member</th>
              <th className="px-4 py-3">Role</th>
              <th className="px-4 py-3">Status</th>
              <th className="px-4 py-3 text-right">Actions</th>
            </tr>
          </thead>
          <tbody className="divide-y divide-slate-100">
            {membersQuery.data?.map((m) => {
              const isSelf = m.membershipId === user?.membershipId;
              return (
                <tr key={m.membershipId}>
                  <td className="px-4 py-3">
                    <div className="font-medium text-slate-900">
                      {m.fullName} {isSelf && <span className="text-xs text-slate-400">(You)</span>}
                    </div>
                    <div className="text-xs text-slate-500">{m.email}</div>
                  </td>
                  <td className="px-4 py-3">
                    <select
                      aria-label={`Role for ${m.fullName}`}
                      value={m.role}
                      disabled={updateMutation.isPending}
                      onChange={(e) =>
                        updateMutation.mutate({
                          memberId: m.membershipId,
                          payload: { role: e.target.value as Role },
                        })
                      }
                      className="rounded border border-slate-300 px-2 py-1 text-xs"
                    >
                      {ROLES.map((r) => (
                        <option key={r} value={r}>
                          {r}
                        </option>
                      ))}
                    </select>
                  </td>
                  <td className="px-4 py-3">
                    <span
                      className={`inline-flex rounded-full px-2 py-0.5 text-xs font-medium ${
                        m.active
                          ? 'bg-emerald-50 text-emerald-700'
                          : 'bg-slate-100 text-slate-500'
                      }`}
                    >
                      {m.active ? 'Active' : 'Inactive'}
                    </span>
                  </td>
                  <td className="px-4 py-3 text-right">
                    <div className="inline-flex items-center gap-2">
                      <RoleBadge role={m.role} />
                      {!isSelf && (
                        <button
                          type="button"
                          onClick={() => {
                            if (m.active) {
                              setConfirmDeactivate(m);
                            } else {
                              updateMutation.mutate({
                                memberId: m.membershipId,
                                payload: { active: true },
                              });
                            }
                          }}
                          className="rounded border border-slate-300 px-2.5 py-1 text-xs font-medium text-slate-700 hover:bg-slate-50"
                        >
                          {m.active ? 'Deactivate' : 'Reactivate'}
                        </button>
                      )}
                    </div>
                  </td>
                </tr>
              );
            })}
          </tbody>
        </table>
      </div>

      <ConfirmDialog
        open={confirmDeactivate !== null}
        title="Deactivate Member?"
        message={`Deactivating ${confirmDeactivate?.fullName} will immediately prevent them from signing in.`}
        confirmLabel="Deactivate"
        destructive
        pending={updateMutation.isPending}
        onCancel={() => setConfirmDeactivate(null)}
        onConfirm={() =>
          confirmDeactivate &&
          updateMutation.mutate({
            memberId: confirmDeactivate.membershipId,
            payload: { active: false },
          })
        }
      />
    </div>
  );
}
