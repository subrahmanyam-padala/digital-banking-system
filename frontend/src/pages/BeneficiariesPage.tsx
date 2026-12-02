import { FormEvent, useEffect, useState } from 'react';
import { apiFetch } from '../api/client';
import { Beneficiary } from '../types/api';

export function BeneficiariesPage() {
  const [beneficiaries, setBeneficiaries] = useState<Beneficiary[]>([]);
  const [accountNumber, setAccountNumber] = useState('');
  const [nickname, setNickname] = useState('');
  const [loading, setLoading] = useState(true);
  const [submitting, setSubmitting] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [success, setSuccess] = useState<string | null>(null);

  const load = async () => {
    setLoading(true);
    try {
      const data = await apiFetch<Beneficiary[]>('/beneficiaries');
      setBeneficiaries(data);
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Failed to load beneficiaries');
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    load();
  }, []);

  const handleAdd = async (e: FormEvent) => {
    e.preventDefault();
    setSubmitting(true);
    setError(null);
    setSuccess(null);
    try {
      const created = await apiFetch<Beneficiary>('/beneficiaries', {
        method: 'POST',
        body: JSON.stringify({
          destinationAccountNumber: accountNumber,
          nickname,
        }),
      });
      setBeneficiaries((prev) => [created, ...prev.filter((b) => b.id !== created.id)]);
      setAccountNumber('');
      setNickname('');
      setSuccess(`Added beneficiary "${created.nickname}"`);
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Failed to add beneficiary');
    } finally {
      setSubmitting(false);
    }
  };

  const handleDeactivate = async (id: number) => {
    setError(null);
    try {
      await apiFetch<void>(`/beneficiaries/${id}`, { method: 'DELETE' });
      setBeneficiaries((prev) =>
        prev.map((b) => (b.id === id ? { ...b, status: 'INACTIVE' } : b))
      );
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Failed to deactivate beneficiary');
    }
  };

  return (
    <div className="stack">
      <div className="card">
        <h3>Add Beneficiary</h3>
        {error && <div className="alert error">{error}</div>}
        {success && <div className="alert success">{success}</div>}

        <form onSubmit={handleAdd} className="form-inline">
          <label>
            Destination Account Number
            <input
              value={accountNumber}
              onChange={(e) => setAccountNumber(e.target.value)}
              placeholder="BC1234567890"
              required
            />
          </label>
          <label>
            Nickname
            <input
              value={nickname}
              onChange={(e) => setNickname(e.target.value)}
              placeholder="Bob Savings"
              required
            />
          </label>
          <button type="submit" className="btn primary" disabled={submitting}>
            {submitting ? 'Adding...' : 'Add Beneficiary'}
          </button>
        </form>
      </div>

      <div className="card">
        <h3>My Beneficiaries</h3>
        {loading ? (
          <p className="muted">Loading beneficiaries...</p>
        ) : beneficiaries.length === 0 ? (
          <p className="muted">No beneficiaries added yet.</p>
        ) : (
          <div className="list">
            {beneficiaries.map((b) => (
              <div key={b.id} className="list-item">
                <div>
                  <strong>{b.nickname}</strong> ({b.maskedDestinationAccountNumber} · {b.currency})
                </div>
                <div className="row-actions">
                  <span className={`pill ${b.status.toLowerCase()}`}>{b.status}</span>
                  {b.status === 'ACTIVE' && (
                    <button
                      className="btn secondary small"
                      onClick={() => handleDeactivate(b.id)}
                    >
                      Deactivate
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
