import { QueryClient, QueryClientProvider } from '@tanstack/react-query';
import { render, screen } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { describe, expect, it, vi, beforeEach } from 'vitest';
import App from './App';

function renderApp(initialPath = '/login') {
  window.history.pushState({}, '', initialPath);
  const queryClient = new QueryClient({
    defaultOptions: { queries: { retry: false } },
  });
  return render(
    <QueryClientProvider client={queryClient}>
      <App />
    </QueryClientProvider>,
  );
}

describe('FieldOps Frontend', () => {
  beforeEach(() => {
    vi.restoreAllMocks();
  });

  it('renders login page with demo account buttons and fills credentials', async () => {
    vi.stubGlobal(
      'fetch',
      vi.fn().mockResolvedValue({
        ok: false,
        status: 401,
        headers: new Headers({ 'content-type': 'application/json' }),
        json: async () => ({ message: 'Unauthorized' }),
      }),
    );

    renderApp('/login');

    expect(await screen.findByText('FieldOps')).toBeInTheDocument();
    const acmeAdminBtn = screen.getByRole('button', { name: /Acme Admin/i });
    await userEvent.click(acmeAdminBtn);

    const emailInput = screen.getByLabelText(/Email address/i) as HTMLInputElement;
    expect(emailInput.value).toBe('admin@acme.test');
  });

  it('shows role-appropriate navigation for STAFF (no Dashboard, Members, or Settings)', async () => {
    vi.stubGlobal(
      'fetch',
      vi.fn(async (input: RequestInfo | URL) => {
        const url = String(input);
        if (url.includes('/api/auth/me')) {
          return {
            ok: true,
            status: 200,
            headers: new Headers({ 'content-type': 'application/json' }),
            json: async () => ({
              userId: 'u1',
              membershipId: 'm1',
              organisationId: 'o1',
              organisationName: 'Acme Facilities',
              email: 'staff@acme.test',
              fullName: 'Samira Patel',
              role: 'STAFF',
            }),
          };
        }
        if (url.includes('/api/categories')) {
          return {
            ok: true,
            status: 200,
            headers: new Headers({ 'content-type': 'application/json' }),
            json: async () => [],
          };
        }
        if (url.includes('/api/work-orders')) {
          return {
            ok: true,
            status: 200,
            headers: new Headers({ 'content-type': 'application/json' }),
            json: async () => ({
              items: [],
              page: 0,
              size: 10,
              totalElements: 0,
              totalPages: 0,
              hasNext: false,
              hasPrevious: false,
            }),
          };
        }
        return {
          ok: true,
          status: 200,
          headers: new Headers({ 'content-type': 'application/json' }),
          json: async () => ({}),
        };
      }),
    );

    renderApp('/work-orders');

    expect(await screen.findByText('My Assigned Work Orders')).toBeInTheDocument();
    expect(screen.queryByText('Dashboard')).not.toBeInTheDocument();
    expect(screen.queryByText('Members')).not.toBeInTheDocument();
    expect(screen.queryByText('Organisation Settings')).not.toBeInTheDocument();
    expect(await screen.findByText('No work orders found')).toBeInTheDocument();
  });

  it('renders dashboard metrics for ADMIN', async () => {
    vi.stubGlobal(
      'fetch',
      vi.fn(async (input: RequestInfo | URL) => {
        const url = String(input);
        if (url.includes('/api/auth/me')) {
          return {
            ok: true,
            status: 200,
            headers: new Headers({ 'content-type': 'application/json' }),
            json: async () => ({
              userId: 'u1',
              membershipId: 'm1',
              organisationId: 'o1',
              organisationName: 'Acme Facilities',
              email: 'admin@acme.test',
              fullName: 'Alice Morgan',
              role: 'ADMIN',
            }),
          };
        }
        if (url.includes('/api/dashboard/summary')) {
          return {
            ok: true,
            status: 200,
            headers: new Headers({ 'content-type': 'application/json' }),
            json: async () => ({
              totalWorkOrders: 5,
              openWorkOrders: 1,
              assignedWorkOrders: 1,
              inProgressWorkOrders: 1,
              blockedWorkOrders: 1,
              completedWorkOrders: 1,
              cancelledWorkOrders: 0,
              overdueWorkOrders: 1,
              recentActivities: [],
            }),
          };
        }
        return {
          ok: true,
          status: 200,
          headers: new Headers({ 'content-type': 'application/json' }),
          json: async () => ({}),
        };
      }),
    );

    renderApp('/dashboard');

    expect(await screen.findByText('Operational Dashboard')).toBeInTheDocument();
    expect(screen.getByText('Total Work Orders')).toBeInTheDocument();
    expect(screen.getByText('5')).toBeInTheDocument();
    expect(screen.getByText('Members')).toBeInTheDocument();
    expect(screen.getByText('Organisation Settings')).toBeInTheDocument();
  });
});
