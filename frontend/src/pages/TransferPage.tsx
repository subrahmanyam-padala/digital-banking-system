import { FormEvent, useEffect, useState } from 'react';
import { apiFetch } from '../api/client';
import { Account, Beneficiary, TransferReceipt } from '../types/api';

export function TransferPage() {
  const [accounts, setAccounts] = useState<Account[]>([]);
  const [beneficiaries, setBeneficiaries] = useState<Beneficiary[]>([]);
  const [sourceAccountId, setSourceAccountId] = useState<number>(0);
  const [beneficiaryId, setBeneficiaryId] = useState<number>(0);
  const [amount, setAmount] = useState('');
  const [description, setDescription] = useState('');
  const [step, setStep] = useState<'form' | 'confirm' | 'receipt'>('form');
  const [idempotencyKey, setIdempotencyKey] = useState<string>('');
  const [receipt, setReceipt] = useState<TransferReceipt | null>(null);
  const [submitting, setSubmitting] = useState(false);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    const load = async () => {
      try {
        const [accts, bens] = await Promise.all([
          apiFetch<Account[]>('/accounts'),
          apiFetch<Beneficiary[]>('/beneficiaries'),
        ]);
        const activeAccts = accts.filter((a) => a.status === 'ACTIVE');
        const activeBens = bens.filter((b) => b.status === 'ACTIVE');
        setAccounts(activeAccts);
        setBeneficiaries(activeBens);
        if (activeAccts.length > 0) setSourceAccountId(activeAccts[0].id);
        if (activeBens.length > 0) setBeneficiaryId(activeBens[0].id);
      } catch (err) {
        setError(err instanceof Error ? err.message : 'Failed to load transfer data');
      }
    };
    load();
  }, []);

  const selectedAccount = accounts.find((a) => a.id === sourceAccountId);
  const selectedBeneficiary = beneficiaries.find((b) => b.id === beneficiaryId);

  const handleReview = (e: FormEvent) => {
    e.preventDefault();
    setError(null);
    setIdempotencyKey(crypto.randomUUID());
    setStep('confirm');
  };

  const handleConfirm = async () => {
    if (submitting || !selectedAccount) return;
    setSubmitting(true);
    setError(null);
    try {
      const res = await apiFetch<TransferReceipt>('/transfers', {
        method: 'POST',
        headers: {
          'Idempotency-Key': idempotencyKey,
        },
        body: JSON.stringify({
          sourceAccountId,
          beneficiaryId,
          amount: Number(amount),
          currency: selectedAccount.currency,
          description: description || null,
        }),
      });
      setReceipt(res);
      setStep('receipt');
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Transfer failed');
    } finally {
      setSubmitting(false);
    }
  };

  if (step === 'receipt' && receipt) {
    return (
      <div className="card">
        <span className="pill active">{receipt.status}</span>
        <h3>Transfer Receipt</h3>
        <div className="stack small-gap">
          <p><strong>Reference:</strong> {receipt.transferReference}</p>
          <p><strong>From:</strong> {receipt.maskedSourceAccount}</p>
          <p><strong>To:</strong> {receipt.beneficiaryNickname} ({receipt.maskedDestinationAccount})</p>
          <p><strong>Amount:</strong> {Number(receipt.amount).toFixed(2)} {receipt.currency}</p>
          {receipt.description && <p><strong>Description:</strong> {receipt.description}</p>}
          <p><strong>Timestamp:</strong> {new Date(receipt.createdAt).toLocaleString()}</p>
        </div>
        <button
          className="btn primary"
          onClick={() => {
            setStep('form');
            setAmount('');
            setDescription('');
            setReceipt(null);
          }}
        >
          New Transfer
        </button>
      </div>
    );
  }

  if (step === 'confirm') {
    return (
      <div className="card">
        <h3>Confirm Transfer</h3>
        {error && <div className="alert error">{error}</div>}
        <p><strong>From:</strong> {selectedAccount?.accountType} ({selectedAccount?.maskedAccountNumber})</p>
        <p><strong>To:</strong> {selectedBeneficiary?.nickname} ({selectedBeneficiary?.maskedDestinationAccountNumber})</p>
        <p><strong>Amount:</strong> {Number(amount).toFixed(2)} {selectedAccount?.currency}</p>
        {description && <p><strong>Description:</strong> {description}</p>}
        <p className="muted small">Idempotency Key: {idempotencyKey}</p>
        <div className="row-actions">
          <button className="btn secondary" onClick={() => setStep('form')} disabled={submitting}>
            Back
          </button>
          <button className="btn primary" onClick={handleConfirm} disabled={submitting}>
            {submitting ? 'Processing...' : 'Confirm & Send'}
          </button>
        </div>
      </div>
    );
  }

  return (
    <div className="card">
      <h3>Internal Fund Transfer</h3>
      {error && <div className="alert error">{error}</div>}

      {accounts.length === 0 || beneficiaries.length === 0 ? (
        <p className="muted">
          You need at least one ACTIVE account and one ACTIVE beneficiary to initiate a transfer.
        </p>
      ) : (
        <form onSubmit={handleReview} className="form-grid">
          <label>
            Source Account
            <select
              value={sourceAccountId}
              onChange={(e) => setSourceAccountId(Number(e.target.value))}
            >
              {accounts.map((a) => (
                <option key={a.id} value={a.id}>
                  {a.accountType} ({a.maskedAccountNumber}) — {Number(a.balance).toFixed(2)} {a.currency}
                </option>
              ))}
            </select>
          </label>

          <label>
            Beneficiary
            <select
              value={beneficiaryId}
              onChange={(e) => setBeneficiaryId(Number(e.target.value))}
            >
              {beneficiaries.map((b) => (
                <option key={b.id} value={b.id}>
                  {b.nickname} ({b.maskedDestinationAccountNumber})
                </option>
              ))}
            </select>
          </label>

          <label>
            Amount ({selectedAccount?.currency})
            <input
              type="number"
              step="0.01"
              min="0.01"
              value={amount}
              onChange={(e) => setAmount(e.target.value)}
              required
            />
          </label>

          <label>
            Description (optional)
            <input
              type="text"
              maxLength={255}
              value={description}
              onChange={(e) => setDescription(e.target.value)}
              placeholder="Monthly rent"
            />
          </label>

          <button type="submit" className="btn primary">
            Review Transfer
          </button>
        </form>
      )}
    </div>
  );
}
