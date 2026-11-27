import { useQuery } from '@tanstack/react-query';

interface HealthResponse {
  status: string;
  database: string;
  service: string;
}

async function fetchHealth(): Promise<HealthResponse> {
  const response = await fetch('/api/health');
  if (!response.ok) {
    throw new Error(`Health check failed with status ${response.status}`);
  }
  return response.json();
}

export default function App() {
  const { data, isLoading, isError, error } = useQuery({
    queryKey: ['health'],
    queryFn: fetchHealth,
  });

  return (
    <main className="min-h-screen flex items-center justify-center p-6">
      <div className="w-full max-w-md rounded-lg border border-slate-200 bg-white p-6 shadow-sm">
        <h1 className="text-xl font-semibold text-slate-900">FieldOps Platform</h1>
        <p className="mt-1 text-sm text-slate-600">
          Multi-Tenant Business Operations &amp; Work Order Management
        </p>

        <div className="mt-5 rounded-md border border-slate-200 bg-slate-50 p-4 text-sm">
          <div className="font-medium text-slate-700">System Connectivity</div>
          {isLoading && <p className="mt-2 text-slate-500">Checking backend health...</p>}
          {isError && (
            <p className="mt-2 text-red-600">
              Backend unavailable: {error instanceof Error ? error.message : 'Unknown error'}
            </p>
          )}
          {data && (
            <dl className="mt-2 space-y-1">
              <div className="flex justify-between">
                <dt className="text-slate-500">Service</dt>
                <dd className="font-mono text-slate-900">{data.service}</dd>
              </div>
              <div className="flex justify-between">
                <dt className="text-slate-500">API Status</dt>
                <dd className="font-medium text-emerald-700">{data.status}</dd>
              </div>
              <div className="flex justify-between">
                <dt className="text-slate-500">Database</dt>
                <dd className="font-medium text-emerald-700">{data.database}</dd>
              </div>
            </dl>
          )}
        </div>
      </div>
    </main>
  );
}
