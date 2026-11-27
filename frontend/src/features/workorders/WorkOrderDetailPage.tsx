import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { ArrowLeft, Calendar, Edit3, MapPin, MessageSquare, User } from 'lucide-react';
import { useState, type FormEvent } from 'react';
import { Link, useParams } from 'react-router-dom';
import { ApiClientError, apiFetch } from '../../api/client';
import type {
  AuditEvent,
  Member,
  WorkOrder,
  WorkOrderComment,
  WorkOrderStatus,
} from '../../api/types';
import { useAuth } from '../../app/AuthContext';
import { PriorityBadge, StatusBadge } from '../../components/Badges';
import { ConfirmDialog } from '../../components/ConfirmDialog';
import { AlertBanner, ErrorState, LoadingState } from '../../components/States';

export function WorkOrderDetailPage() {
  const { id } = useParams<{ id: string }>();
  const { user } = useAuth();
  const queryClient = useQueryClient();

  const [assigneeId, setAssigneeId] = useState('');
  const [commentBody, setCommentBody] = useState('');
  const [feedback, setFeedback] = useState<{ variant: 'success' | 'error'; message: string } | null>(
    null,
  );
  const [pendingCancel, setPendingCancel] = useState<WorkOrderStatus | null>(null);

  const canManage = user?.role === 'ADMIN' || user?.role === 'MANAGER';

  const workOrderQuery = useQuery({
    queryKey: ['work-order', id],
    queryFn: () => apiFetch<WorkOrder>(`/api/work-orders/${id}`),
    enabled: Boolean(id),
  });

  const commentsQuery = useQuery({
    queryKey: ['work-order-comments', id],
    queryFn: () => apiFetch<WorkOrderComment[]>(`/api/work-orders/${id}/comments`),
    enabled: Boolean(id),
  });

  const activitiesQuery = useQuery({
    queryKey: ['work-order-activities', id],
    queryFn: () => apiFetch<AuditEvent[]>(`/api/work-orders/${id}/activities`),
    enabled: Boolean(id),
  });

  const membersQuery = useQuery({
    queryKey: ['members'],
    queryFn: () => apiFetch<Member[]>('/api/organisations/current/members'),
    enabled: canManage,
  });

  const refreshAll = () => {
    void queryClient.invalidateQueries({ queryKey: ['work-order', id] });
    void queryClient.invalidateQueries({ queryKey: ['work-order-comments', id] });
    void queryClient.invalidateQueries({ queryKey: ['work-order-activities', id] });
    void queryClient.invalidateQueries({ queryKey: ['work-orders'] });
    void queryClient.invalidateQueries({ queryKey: ['dashboard-summary'] });
  };

  const assignMutation = useMutation({
    mutationFn: (assigneeMembershipId: string) =>
      apiFetch<WorkOrder>(`/api/work-orders/${id}/assign`, {
        method: 'POST',
        body: JSON.stringify({ assigneeMembershipId }),
      }),
    onSuccess: () => {
      setFeedback({ variant: 'success', message: 'Work order assigned.' });
      refreshAll();
    },
    onError: (err) => {
      setFeedback({
        variant: 'error',
        message: err instanceof ApiClientError ? err.message : 'Assignment failed.',
      });
    },
  });

  const transitionMutation = useMutation({
    mutationFn: (targetStatus: WorkOrderStatus) =>
      apiFetch<WorkOrder>(`/api/work-orders/${id}/transition`, {
        method: 'POST',
        body: JSON.stringify({ targetStatus }),
      }),
    onSuccess: (updated) => {
      setPendingCancel(null);
      setFeedback({
        variant: 'success',
        message: `Status updated to ${updated.status.replace('_', ' ')}.`,
      });
      refreshAll();
    },
    onError: (err) => {
      setPendingCancel(null);
      setFeedback({
        variant: 'error',
        message: err instanceof ApiClientError ? err.message : 'Status transition failed.',
      });
    },
  });

  const commentMutation = useMutation({
    mutationFn: (body: string) =>
      apiFetch<WorkOrderComment>(`/api/work-orders/${id}/comments`, {
        method: 'POST',
        body: JSON.stringify({ body }),
      }),
    onSuccess: () => {
      setCommentBody('');
      setFeedback({ variant: 'success', message: 'Comment added.' });
      refreshAll();
    },
    onError: (err) => {
      setFeedback({
        variant: 'error',
        message: err instanceof ApiClientError ? err.message : 'Failed to post comment.',
      });
    },
  });

  if (workOrderQuery.isLoading) return <LoadingState label="Loading work order..." />;
  if (workOrderQuery.isError) {
    return (
      <ErrorState
        message={
          workOrderQuery.error instanceof Error
            ? workOrderQuery.error.message
            : 'Unable to load work order.'
        }
        onRetry={() => void workOrderQuery.refetch()}
      />
    );
  }

  const wo = workOrderQuery.data;
  if (!wo) return null;

  const isTerminal = wo.status === 'COMPLETED' || wo.status === 'CANCELLED';

  const handleTransitionClick = (target: WorkOrderStatus) => {
    if (target === 'CANCELLED') {
      setPendingCancel(target);
      return;
    }
    transitionMutation.mutate(target);
  };

  const handleCommentSubmit = (e: FormEvent) => {
    e.preventDefault();
    if (!commentBody.trim()) return;
    commentMutation.mutate(commentBody);
  };

  return (
    <div className="space-y-6">
      <div className="flex flex-col gap-3 sm:flex-row sm:items-start sm:justify-between">
        <div>
          <Link
            to="/work-orders"
            className="inline-flex items-center gap-1 text-xs font-medium text-slate-600 hover:text-slate-900"
          >
            <ArrowLeft className="h-3.5 w-3.5" />
            <span>Back to work orders</span>
          </Link>
          <div className="mt-2 flex flex-wrap items-center gap-2">
            <h1 className="text-xl font-semibold text-slate-900">{wo.title}</h1>
            <StatusBadge status={wo.status} />
            <PriorityBadge priority={wo.priority} />
          </div>
          <p className="mt-1 text-xs text-slate-500">
            Category: {wo.categoryName} · Created by {wo.createdByName} on{' '}
            {new Date(wo.createdAt).toLocaleDateString()}
          </p>
        </div>

        {canManage && !isTerminal && (
          <Link
            to={`/work-orders/${wo.id}/edit`}
            className="inline-flex items-center gap-1.5 rounded-md border border-slate-300 bg-white px-3 py-1.5 text-sm font-medium text-slate-700 hover:bg-slate-50"
          >
            <Edit3 className="h-4 w-4" />
            <span>Edit</span>
          </Link>
        )}
      </div>

      {feedback && <AlertBanner variant={feedback.variant} message={feedback.message} />}

      <div className="grid grid-cols-1 gap-6 lg:grid-cols-3">
        {/* Left 2 columns: Description, Comments, Activity */}
        <div className="space-y-6 lg:col-span-2">
          <section className="rounded-lg border border-slate-200 bg-white p-5 shadow-sm">
            <h2 className="text-sm font-semibold text-slate-900">Description</h2>
            <p className="mt-2 whitespace-pre-wrap text-sm leading-relaxed text-slate-700">
              {wo.description}
            </p>
          </section>

          <section className="rounded-lg border border-slate-200 bg-white p-5 shadow-sm">
            <h2 className="flex items-center gap-1.5 text-sm font-semibold text-slate-900">
              <MessageSquare className="h-4 w-4 text-slate-500" />
              <span>Comments</span>
            </h2>

            <div className="mt-4 space-y-3">
              {commentsQuery.data?.length === 0 && (
                <p className="text-sm text-slate-500">No comments yet.</p>
              )}
              {commentsQuery.data?.map((c) => (
                <div key={c.id} className="rounded-md border border-slate-100 bg-slate-50 p-3">
                  <div className="flex items-center justify-between text-xs text-slate-500">
                    <span className="font-medium text-slate-800">{c.authorName}</span>
                    <span>{new Date(c.createdAt).toLocaleString()}</span>
                  </div>
                  <p className="mt-1 whitespace-pre-wrap text-sm text-slate-700">{c.body}</p>
                </div>
              ))}
            </div>

            <form onSubmit={handleCommentSubmit} className="mt-4 space-y-2">
              <textarea
                rows={2}
                value={commentBody}
                onChange={(e) => setCommentBody(e.target.value)}
                placeholder="Add a progress update or comment..."
                className="w-full rounded-md border border-slate-300 px-3 py-2 text-sm focus:border-sky-500 focus:outline-none focus:ring-1 focus:ring-sky-500"
              />
              <div className="flex justify-end">
                <button
                  type="submit"
                  disabled={commentMutation.isPending || !commentBody.trim()}
                  className="rounded-md bg-slate-900 px-3 py-1.5 text-sm font-medium text-white hover:bg-slate-800 disabled:opacity-50"
                >
                  {commentMutation.isPending ? 'Posting...' : 'Add Comment'}
                </button>
              </div>
            </form>
          </section>

          <section className="rounded-lg border border-slate-200 bg-white p-5 shadow-sm">
            <h2 className="text-sm font-semibold text-slate-900">Activity History</h2>
            {activitiesQuery.data?.length === 0 ? (
              <p className="mt-2 text-sm text-slate-500">No activity recorded.</p>
            ) : (
              <ul className="mt-3 divide-y divide-slate-100">
                {activitiesQuery.data?.map((act) => (
                  <li key={act.id} className="py-2.5 text-sm">
                    <div className="flex items-center justify-between gap-2">
                      <span className="font-medium text-slate-900">{act.summary}</span>
                      <span className="text-xs text-slate-400">
                        {new Date(act.createdAt).toLocaleString()}
                      </span>
                    </div>
                    <div className="text-xs text-slate-500">By {act.actorName}</div>
                  </li>
                ))}
              </ul>
            )}
          </section>
        </div>

        {/* Right column: Details, Assignment, Workflow Transitions */}
        <div className="space-y-6">
          <section className="rounded-lg border border-slate-200 bg-white p-5 shadow-sm space-y-3 text-sm">
            <h2 className="font-semibold text-slate-900">Details</h2>
            <div className="flex items-center gap-2 text-slate-700">
              <MapPin className="h-4 w-4 text-slate-400" />
              <span>{wo.location}</span>
            </div>
            <div className="flex items-center gap-2 text-slate-700">
              <Calendar className="h-4 w-4 text-slate-400" />
              <span>Due: {wo.dueDate || 'Not set'}</span>
            </div>
            <div className="flex items-center gap-2 text-slate-700">
              <User className="h-4 w-4 text-slate-400" />
              <span>Assignee: {wo.assignedToName || 'Unassigned'}</span>
            </div>
          </section>

          {canManage && !isTerminal && (
            <section className="rounded-lg border border-slate-200 bg-white p-5 shadow-sm space-y-3">
              <h2 className="text-sm font-semibold text-slate-900">Assignment</h2>
              <select
                aria-label="Select employee to assign"
                value={assigneeId || wo.assignedToMembershipId || ''}
                onChange={(e) => setAssigneeId(e.target.value)}
                className="w-full rounded-md border border-slate-300 px-3 py-2 text-sm"
              >
                <option value="">Select employee...</option>
                {membersQuery.data
                  ?.filter((m) => m.active)
                  .map((m) => (
                    <option key={m.membershipId} value={m.membershipId}>
                      {m.fullName} ({m.role})
                    </option>
                  ))}
              </select>
              <button
                type="button"
                disabled={assignMutation.isPending || !(assigneeId || wo.assignedToMembershipId)}
                onClick={() => assignMutation.mutate(assigneeId || wo.assignedToMembershipId!)}
                className="w-full rounded-md border border-slate-300 bg-white px-3 py-1.5 text-sm font-medium text-slate-800 hover:bg-slate-50 disabled:opacity-50"
              >
                {assignMutation.isPending ? 'Assigning...' : 'Assign Employee'}
              </button>
            </section>
          )}

          <section className="rounded-lg border border-slate-200 bg-white p-5 shadow-sm space-y-3">
            <h2 className="text-sm font-semibold text-slate-900">Workflow Actions</h2>
            {wo.allowedTransitions.length === 0 ? (
              <p className="text-xs text-slate-500">No further status transitions available.</p>
            ) : (
              <div className="space-y-2">
                {wo.allowedTransitions.map((target) => {
                  const isCancel = target === 'CANCELLED';
                  return (
                    <button
                      key={target}
                      type="button"
                      disabled={transitionMutation.isPending}
                      onClick={() => handleTransitionClick(target)}
                      className={`w-full rounded-md px-3 py-2 text-sm font-medium transition ${
                        isCancel
                          ? 'border border-red-300 bg-white text-red-700 hover:bg-red-50'
                          : 'bg-slate-900 text-white hover:bg-slate-800'
                      }`}
                    >
                      Mark as {target.replace('_', ' ')}
                    </button>
                  );
                })}
              </div>
            )}
          </section>
        </div>
      </div>

      <ConfirmDialog
        open={pendingCancel !== null}
        title="Cancel Work Order?"
        message="Cancelling this work order is permanent and will be recorded in the audit history."
        confirmLabel="Cancel Work Order"
        destructive
        pending={transitionMutation.isPending}
        onCancel={() => setPendingCancel(null)}
        onConfirm={() => pendingCancel && transitionMutation.mutate(pendingCancel)}
      />
    </div>
  );
}
