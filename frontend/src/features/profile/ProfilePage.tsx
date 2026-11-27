import { useMutation } from '@tanstack/react-query';
import { useState, type FormEvent } from 'react';
import { ApiClientError, apiFetch } from '../../api/client';
import { useAuth } from '../../app/AuthContext';
import { RoleBadge } from '../../components/Badges';
import { AlertBanner } from '../../components/States';

export function ProfilePage() {
  const { user, refreshUser } = useAuth();
  const [fullName, setFullName] = useState(user?.fullName || '');
  const [currentPassword, setCurrentPassword] = useState('');
  const [newPassword, setNewPassword] = useState('');
  const [feedback, setFeedback] = useState<{ variant: 'success' | 'error'; message: string } | null>(
    null,
  );

  const mutation = useMutation({
    mutationFn: () =>
      apiFetch('/api/profile', {
        method: 'PATCH',
        body: JSON.stringify({
          fullName,
          ...(newPassword ? { currentPassword, newPassword } : {}),
        }),
      }),
    onSuccess: async () => {
      setCurrentPassword('');
      setNewPassword('');
      await refreshUser();
      setFeedback({ variant: 'success', message: 'Profile updated successfully.' });
    },
    onError: (err) => {
      setFeedback({
        variant: 'error',
        message: err instanceof ApiClientError ? err.message : 'Failed to update profile.',
      });
    },
  });

  if (!user) return null;

  const handleSubmit = (e: FormEvent) => {
    e.preventDefault();
    setFeedback(null);
    mutation.mutate();
  };

  return (
    <div className="mx-auto max-w-xl space-y-6">
      <div>
        <h1 className="text-xl font-semibold text-slate-900">User Profile</h1>
        <p className="text-sm text-slate-600">Manage your account details and password.</p>
      </div>

      <div className="rounded-lg border border-slate-200 bg-white p-5 shadow-sm">
        <dl className="grid grid-cols-2 gap-4 text-sm">
          <div>
            <dt className="text-slate-500">Email</dt>
            <dd className="font-medium text-slate-900">{user.email}</dd>
          </div>
          <div>
            <dt className="text-slate-500">Organisation</dt>
            <dd className="font-medium text-slate-900">{user.organisationName}</dd>
          </div>
          <div>
            <dt className="text-slate-500">Role</dt>
            <dd className="mt-0.5">
              <RoleBadge role={user.role} />
            </dd>
          </div>
        </dl>
      </div>

      <form
        onSubmit={handleSubmit}
        className="space-y-4 rounded-lg border border-slate-200 bg-white p-5 shadow-sm"
      >
        {feedback && <AlertBanner variant={feedback.variant} message={feedback.message} />}

        <div>
          <label htmlFor="profile-name" className="block text-sm font-medium text-slate-700">
            Full name
          </label>
          <input
            id="profile-name"
            type="text"
            required
            value={fullName}
            onChange={(e) => setFullName(e.target.value)}
            className="mt-1 w-full rounded-md border border-slate-300 px-3 py-2 text-sm"
          />
        </div>

        <hr className="border-slate-200" />
        <p className="text-xs font-medium uppercase tracking-wider text-slate-500">
          Change Password (Optional)
        </p>

        <div>
          <label htmlFor="current-pw" className="block text-sm font-medium text-slate-700">
            Current password
          </label>
          <input
            id="current-pw"
            type="password"
            value={currentPassword}
            onChange={(e) => setCurrentPassword(e.target.value)}
            className="mt-1 w-full rounded-md border border-slate-300 px-3 py-2 text-sm"
          />
        </div>

        <div>
          <label htmlFor="new-pw" className="block text-sm font-medium text-slate-700">
            New password (min 8 characters)
          </label>
          <input
            id="new-pw"
            type="password"
            minLength={8}
            value={newPassword}
            onChange={(e) => setNewPassword(e.target.value)}
            className="mt-1 w-full rounded-md border border-slate-300 px-3 py-2 text-sm"
          />
        </div>

        <div className="flex justify-end">
          <button
            type="submit"
            disabled={mutation.isPending}
            className="rounded-md bg-slate-900 px-4 py-2 text-sm font-medium text-white hover:bg-slate-800 disabled:opacity-50"
          >
            {mutation.isPending ? 'Saving...' : 'Update Profile'}
          </button>
        </div>
      </form>
    </div>
  );
}
