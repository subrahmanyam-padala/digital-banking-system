import { useEffect, useState } from 'react'

interface HealthStatus {
  status: string
  service: string
  database: string
  timestamp: string
}

const API_BASE_URL =
  import.meta.env.VITE_API_BASE_URL ?? 'http://localhost:8080/api/v1'

export default function App() {
  const [health, setHealth] = useState<HealthStatus | null>(null)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState<string | null>(null)

  const fetchHealth = async () => {
    setLoading(true)
    setError(null)
    try {
      const response = await fetch(`${API_BASE_URL}/health`)
      if (!response.ok) {
        throw new Error(`HTTP ${response.status}`)
      }
      const data: HealthStatus = await response.json()
      setHealth(data)
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Unable to reach backend')
      setHealth(null)
    } finally {
      setLoading(false)
    }
  }

  useEffect(() => {
    fetchHealth()
  }, [])

  const pillClass = loading
    ? 'loading'
    : health?.status === 'UP'
      ? 'up'
      : 'down'

  const pillText = loading
    ? 'Checking...'
    : health?.status ?? 'UNREACHABLE'

  return (
    <main className="container">
      <span className="badge">Milestone 0 — Foundation</span>
      <h1>BankCore</h1>
      <p className="subtitle">
        Digital Banking &amp; Transaction Management System (Simulated Environment)
      </p>

      <section className="status-card">
        <div className="status-header">
          <span className="status-title">Backend &amp; Database Health</span>
          <span className={`status-pill ${pillClass}`}>{pillText}</span>
        </div>

        {error && (
          <div className="status-details">
            <p>Error: {error}</p>
          </div>
        )}

        {health && (
          <div className="status-details">
            <p>
              <strong>Service:</strong> {health.service}
            </p>
            <p>
              <strong>Database:</strong> {health.database}
            </p>
            <p>
              <strong>Checked at:</strong>{' '}
              {new Date(health.timestamp).toLocaleString()}
            </p>
          </div>
        )}

        <button className="refresh-btn" onClick={fetchHealth} disabled={loading}>
          Refresh Status
        </button>
      </section>
    </main>
  )
}
