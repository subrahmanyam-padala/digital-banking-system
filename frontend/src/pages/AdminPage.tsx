import { useEffect, useState } from 'react';
import { apiFetch } from '../api/client';
import { AdminDashboard, RiskFlag } from '../types/api';

export function AdminPage() {
  const [dashboard, setDashboard] = useState<AdminDashboard | null>(null);
  const [flags, setFlags] = useState<RiskFlag[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  const load = async () => {
    setLoading(true);
    setError(null);
    try {
      const [dash, riskFlags] = await Promise.all([
        apiFetch<AdminDashboard>('/admin/dashboard'),
        apiFetch<RiskFlag[]>('/admin/risk-flags'),
      ]);
      setDashboard(dash);
      setFlags(riskFlags);
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Failed to load admin dashboard');
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    load();
  }, []);

  const handleReview = async (id: number) => {
    setError(null);
    try {
      const updated = await apiFetch<RiskFlag>(`/admin/risk-flags/${id}/review`, {
        method: 'PATCH',
      });
      setFlags((prev) => prev.map((f) => (f.id === id ? updated : f)));
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Failed to mark risk flag reviewed');
    }
  };

  if (loading) return <div className="card">Loading admin dashboard...</div>;
  if (error) return <div className="alert error">{error}</div>;

  return (
    <div className="stack">
      {dashboard && (
        <div className="grid-3">
          <div className="card">
            <p className="muted small">Total Accounts</p>
            <h2>{dashboard.totalAccounts}</h2>
          </div>
          <div className="card">
            <p className="muted small">Total Simulated Balance</p>
            <h2>${Number(dashboard.totalSimulatedBalance).toFixed(2)}</h2>
          </div>
          <div className="card">
            <p className="muted small">Open Risk Flags</p>
            <h2>{dashboard.openRiskFlags}</h2>
          </div>
        </div>
      )}

      <div className="card">
        <h3>Risk Flags (Educational Review)</h3>
        {flags.length === 0 ? (
          <p className="muted">No risk flags recorded.</p>
        ) : (
          <div className="list">
            {flags.map((f) => (
              <div key={f.id} className="list-item">
                <div>
                  <strong>{f.ruleName}</strong> — {f.transferReference}
                  <p className="muted small">{f.reason}</p>
                </div>
                <div className="row-actions">
                  <span className={`pill ${f.status.toLowerCase()}`}>{f.status}</span>
                  {f.status === 'OPEN' && (
                    <button
                      className="btn primary small"
                      onClick={() => handleReview(f.id)}
                    >
                      Mark Reviewed
                    </button>
                  )}
                </div>
              </div>
            ))}
          </div>
        )}
      </div>
    </div>
  );
}
