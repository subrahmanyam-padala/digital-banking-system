import { useEffect, useState } from 'react';
import { apiFetch } from '../api/client';
import { Account, NotificationItem } from '../types/api';

export function DashboardPage() {
  const [accounts, setAccounts] = useState<Account[]>([]);
  const [notifications, setNotifications] = useState<NotificationItem[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    const load = async () => {
      setLoading(true);
      setError(null);
      try {
        const [accts, notifs] = await Promise.all([
          apiFetch<Account[]>('/accounts'),
          apiFetch<NotificationItem[]>('/notifications'),
        ]);
        setAccounts(accts);
        setNotifications(notifs);
      } catch (err) {
        setError(err instanceof Error ? err.message : 'Failed to load dashboard');
      } finally {
        setLoading(false);
      }
    };
    load();
  }, []);

  if (loading) return <div className="card">Loading dashboard...</div>;
  if (error) return <div className="alert error">{error}</div>;

  const totalBalance = accounts.reduce((sum, a) => sum + Number(a.balance), 0);

  return (
    <div className="stack">
      <div className="grid-2">
        <div className="card">
          <p className="muted small">Total Simulated Balance</p>
          <h2>${totalBalance.toFixed(2)}</h2>
        </div>
        <div className="card">
          <p className="muted small">Active Accounts</p>
          <h2>{accounts.filter((a) => a.status === 'ACTIVE').length}</h2>
        </div>
      </div>

      <div className="card">
        <h3>Your Accounts</h3>
        {accounts.length === 0 ? (
          <p className="muted">No accounts yet. Open one from the Accounts tab.</p>
        ) : (
          <div className="list">
            {accounts.map((a) => (
              <div key={a.id} className="list-item">
                <div>
                  <strong>{a.accountType}</strong> ({a.maskedAccountNumber})
                </div>
                <div>
                  <strong>
                    {Number(a.balance).toFixed(2)} {a.currency}
                  </strong>{' '}
                  <span className={`pill ${a.status.toLowerCase()}`}>{a.status}</span>
                </div>
              </div>
            ))}
          </div>
        )}
      </div>

      <div className="card">
        <h3>Recent Notifications</h3>
        {notifications.length === 0 ? (
          <p className="muted">No notifications yet.</p>
        ) : (
          <div className="list">
            {notifications.slice(0, 5).map((n) => (
              <div key={n.id} className="list-item">
                <div>
                  <strong>{n.title}</strong>
                  <p className="muted small">{n.message}</p>
                </div>
                <span className="muted small">
                  {new Date(n.createdAt).toLocaleString()}
                </span>
              </div>
            ))}
          </div>
        )}
      </div>
    </div>
  );
}
