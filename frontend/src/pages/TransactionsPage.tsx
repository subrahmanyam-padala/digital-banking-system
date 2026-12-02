import { useEffect, useState } from 'react';
import { apiFetch } from '../api/client';
import {
  Account,
  PagedResponse,
  TransactionDirection,
  TransactionHistoryItem,
  TransferStatus,
} from '../types/api';

export function TransactionsPage() {
  const [accounts, setAccounts] = useState<Account[]>([]);
  const [accountId, setAccountId] = useState<number>(0);
  const [direction, setDirection] = useState<TransactionDirection>('ALL');
  const [status, setStatus] = useState<string>('');
  const [fromDate, setFromDate] = useState('');
  const [toDate, setToDate] = useState('');
  const [page, setPage] = useState(0);
  const [data, setData] = useState<PagedResponse<TransactionHistoryItem> | null>(null);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    apiFetch<Account[]>('/accounts')
      .then((accts) => {
        setAccounts(accts);
        if (accts.length > 0) setAccountId(accts[0].id);
      })
      .catch((err) => setError(err instanceof Error ? err.message : 'Failed to load accounts'));
  }, []);

  useEffect(() => {
    if (!accountId) return;
    const loadTx = async () => {
      setLoading(true);
      setError(null);
      try {
        const params = new URLSearchParams({
          direction,
          page: String(page),
          size: '10',
          sort: 'createdAt,desc',
        });
        if (status) params.set('status', status as TransferStatus);
        if (fromDate) params.set('from', new Date(fromDate).toISOString());
        if (toDate) params.set('to', new Date(toDate + 'T23:59:59Z').toISOString());

        const res = await apiFetch<PagedResponse<TransactionHistoryItem>>(
          `/accounts/${accountId}/transactions?${params.toString()}`
        );
        setData(res);
      } catch (err) {
        setError(err instanceof Error ? err.message : 'Failed to load transactions');
      } finally {
        setLoading(false);
      }
    };
    loadTx();
  }, [accountId, direction, status, fromDate, toDate, page]);

  const handleDownloadCsv = async () => {
    if (!accountId || !fromDate || !toDate) {
      setError('Select both From and To dates to download a CSV statement.');
      return;
    }
    setError(null);
    try {
      const params = new URLSearchParams({
        from: new Date(fromDate).toISOString(),
        to: new Date(toDate + 'T23:59:59Z').toISOString(),
      });
      const csv = await apiFetch<string>(
        `/accounts/${accountId}/statements/csv?${params.toString()}`
      );
      const blob = new Blob([csv], { type: 'text/csv;charset=utf-8;' });
      const url = URL.createObjectURL(blob);
      const a = document.createElement('a');
      a.href = url;
      a.download = `statement-${accountId}.csv`;
      a.click();
      URL.revokeObjectURL(url);
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Failed to download CSV');
    }
  };

  return (
    <div className="stack">
      <div className="card">
        <h3>Transaction History &amp; Statements</h3>
        {error && <div className="alert error">{error}</div>}

        <div className="form-inline">
          <label>
            Account
            <select
              value={accountId}
              onChange={(e) => {
                setAccountId(Number(e.target.value));
                setPage(0);
              }}
            >
              {accounts.map((a) => (
                <option key={a.id} value={a.id}>
                  {a.accountType} ({a.maskedAccountNumber})
                </option>
              ))}
            </select>
          </label>
          <label>
            Direction
            <select
              value={direction}
              onChange={(e) => {
                setDirection(e.target.value as TransactionDirection);
                setPage(0);
              }}
            >
              <option value="ALL">ALL</option>
              <option value="OUTGOING">OUTGOING</option>
              <option value="INCOMING">INCOMING</option>
            </select>
          </label>
          <label>
            Status
            <select
              value={status}
              onChange={(e) => {
                setStatus(e.target.value);
                setPage(0);
              }}
            >
              <option value="">All</option>
              <option value="COMPLETED">COMPLETED</option>
              <option value="PENDING">PENDING</option>
              <option value="FAILED">FAILED</option>
            </select>
          </label>
          <label>
            From
            <input type="date" value={fromDate} onChange={(e) => setFromDate(e.target.value)} />
          </label>
          <label>
            To
            <input type="date" value={toDate} onChange={(e) => setToDate(e.target.value)} />
          </label>
          <button type="button" className="btn secondary" onClick={handleDownloadCsv}>
            Download CSV
          </button>
        </div>
      </div>

      <div className="card">
        {loading ? (
          <p className="muted">Loading transactions...</p>
        ) : !data || data.content.length === 0 ? (
          <p className="muted">No transactions found.</p>
        ) : (
          <>
            <div className="list">
              {data.content.map((t) => (
                <div key={t.transferReference} className="list-item">
                  <div>
                    <strong>{t.transferReference}</strong> ({t.direction})
                    <p className="muted small">
                      {t.maskedSourceAccount} → {t.maskedDestinationAccount}
                      {t.description ? ` · ${t.description}` : ''}
                    </p>
                  </div>
                  <div className="right">
                    <strong>
                      {Number(t.amount).toFixed(2)} {t.currency}
                    </strong>
                    <p className="muted small">
                      {new Date(t.createdAt).toLocaleString()}
                    </p>
                  </div>
                </div>
              ))}
            </div>
            <div className="pagination">
              <button
                className="btn secondary small"
                disabled={page === 0}
                onClick={() => setPage((p) => p - 1)}
              >
                Previous
              </button>
              <span className="muted small">
                Page {data.number + 1} of {Math.max(data.totalPages, 1)}
              </span>
              <button
                className="btn secondary small"
                disabled={page + 1 >= data.totalPages}
                onClick={() => setPage((p) => p + 1)}
              >
                Next
              </button>
            </div>
          </>
        )}
      </div>
    </div>
  );
}
