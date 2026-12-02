import { FormEvent, useEffect, useState } from 'react';
import { apiFetch } from '../api/client';
import { Account, AccountType } from '../types/api';

export function AccountsPage() {
  const [accounts, setAccounts] = useState<Account[]>([]);
  const [selected, setSelected] = useState<Account | null>(null);
  const [accountType, setAccountType] = useState<AccountType>('SAVINGS');
  const [currency, setCurrency] = useState('USD');
  const [openingBalance, setOpeningBalance] = useState('500.00');
  const [loading, setLoading] = useState(true);
  const [submitting, setSubmitting] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [success, setSuccess] = useState<string | null>(null);

  const loadAccounts = async () => {
    setLoading(true);
    try {
      const data = await apiFetch<Account[]>('/accounts');
      setAccounts(data);
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Failed to load accounts');
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    loadAccounts();
  }, []);

  const handleCreate = async (e: FormEvent) => {
    e.preventDefault();
    setSubmitting(true);
    setError(null);
    setSuccess(null);
    try {
      const created = await apiFetch<Account>('/accounts', {
        method: 'POST',
        body: JSON.stringify({
          accountType,
          currency: currency.toUpperCase(),
          openingBalance: Number(openingBalance),
        }),
      });
      setAccounts((prev) => [created, ...prev]);
      setSuccess(`Created ${created.accountType} account (${created.maskedAccountNumber})`);
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Failed to create account');
    } finally {
      setSubmitting(false);
    }
  };

  const viewDetails = async (id: number) => {
    setError(null);
    try {
      const detail = await apiFetch<Account>(`/accounts/${id}`);
      setSelected(detail);
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Failed to load account details');
    }
  };

  return (
    <div className="stack">
      <div className="card">
        <h3>Open Simulated Account</h3>
        {error && <div className="alert error">{error}</div>}
        {success && <div className="alert success">{success}</div>}

        <form onSubmit={handleCreate} className="form-inline">
          <label>
            Type
            <select value={accountType} onChange={(e) => setAccountType(e.target.value as AccountType)}>
              <option value="SAVINGS">SAVINGS</option>
              <option value="CURRENT">CURRENT</option>
            </select>
          </label>
          <label>
            Currency
            <input
              type="text"
              maxLength={3}
              value={currency}
              onChange={(e) => setCurrency(e.target.value.toUpperCase())}
              required
            />
          </label>
          <label>
            Opening Balance
            <input
              type="number"
              step="0.01"
              min="0"
              max="100000"
              value={openingBalance}
              onChange={(e) => setOpeningBalance(e.target.value)}
              required
            />
          </label>
          <button type="submit" className="btn primary" disabled={submitting}>
            {submitting ? 'Creating...' : 'Create Account'}
          </button>
        </form>
      </div>

      <div className="card">
        <h3>My Accounts</h3>
        {loading ? (
          <p className="muted">Loading accounts...</p>
        ) : accounts.length === 0 ? (
          <p className="muted">No accounts found.</p>
        ) : (
          <div className="list">
            {accounts.map((a) => (
              <div key={a.id} className="list-item">
                <div>
                  <strong>{a.accountType}</strong> — {a.maskedAccountNumber}
                </div>
                <div className="row-actions">
                  <strong>
                    {Number(a.balance).toFixed(2)} {a.currency}
                  </strong>
                  <span className={`pill ${a.status.toLowerCase()}`}>{a.status}</span>
                  <button className="btn secondary small" onClick={() => viewDetails(a.id)}>
                    Details
                  </button>
                </div>
              </div>
            ))}
          </div>
        )}
      </div>

      {selected && (
        <div className="card">
          <h3>Account Details ({selected.maskedAccountNumber})</h3>
          <p><strong>ID:</strong> {selected.id}</p>
          <p><strong>Type:</strong> {selected.accountType}</p>
          <p><strong>Balance:</strong> {Number(selected.balance).toFixed(4)} {selected.currency}</p>
          <p><strong>Status:</strong> {selected.status}</p>
          <p><strong>Created:</strong> {new Date(selected.createdAt).toLocaleString()}</p>
        </div>
      )}
    </div>
  );
}
