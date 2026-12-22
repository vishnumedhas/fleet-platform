import { useState } from 'react'
import usePolling from './usePolling'

const API = import.meta.env.VITE_API_URL || 'http://localhost:8080'

function ago(iso) {
  if (!iso) return 'never'
  const s = Math.max(0, Math.round((Date.now() - new Date(iso).getTime()) / 1000))
  if (s < 60) return s + 's ago'
  if (s < 3600) return Math.floor(s / 60) + 'm ago'
  if (s < 86400) return Math.floor(s / 3600) + 'h ago'
  return Math.floor(s / 86400) + 'd ago'
}

const SEVERITY = {
  CRITICAL: 'bg-red-100 text-red-800',
  HIGH: 'bg-orange-100 text-orange-800',
  MEDIUM: 'bg-amber-100 text-amber-800',
  LOW: 'bg-slate-200 text-slate-700',
}

const STATUS = {
  OPEN: 'bg-red-100 text-red-800',
  ACKNOWLEDGED: 'bg-blue-100 text-blue-800',
  RESOLVED: 'bg-green-100 text-green-800',
}

function Tag({ text, styles }) {
  return <span className={`rounded px-2 py-0.5 text-xs font-medium ${styles[text] || 'bg-slate-200'}`}>{text}</span>
}

function Detail({ id, onClose }) {
  const { data, ok } = usePolling(`/api/incidents/${id}`, 3000)
  return (
    <div className="mt-4 rounded border border-slate-300 bg-slate-50 p-4">
      <div className="mb-2 flex items-center justify-between">
        <h3 className="font-semibold">Incident #{id} detail</h3>
        <button onClick={onClose} className="text-sm text-slate-500 hover:text-slate-900">
          Close
        </button>
      </div>
      {!ok && <div className="text-sm text-amber-700">Reconnecting…</div>}
      {!data && ok && <div className="text-sm text-slate-500">Loading…</div>}
      {data && (
        <div className="grid gap-4 lg:grid-cols-2">
          <div>
            <h4 className="mb-1 text-sm font-medium text-slate-600">
              Why it was created ({data.evaluations.length} matching evaluations)
            </h4>
            <ul className="max-h-48 space-y-1 overflow-auto text-xs">
              {data.evaluations.length === 0 && <li className="text-slate-500">No evaluation records.</li>}
              {data.evaluations.map((e) => (
                <li key={e.id} className="rounded bg-white p-2">
                  <span className="text-slate-400">{ago(e.evaluatedAt)}:</span> {e.reason}
                </li>
              ))}
            </ul>
          </div>
          <div>
            <h4 className="mb-1 text-sm font-medium text-slate-600">
              Linked events ({data.events.length})
            </h4>
            <div className="max-h-48 overflow-auto">
              <table className="w-full text-left text-xs">
                <thead className="text-slate-500">
                  <tr>
                    <th>Event</th>
                    <th>Type</th>
                    <th>Payload</th>
                    <th>Device time</th>
                  </tr>
                </thead>
                <tbody>
                  {data.events.map((e) => (
                    <tr key={e.id} className="border-t">
                      <td className="py-1">{e.eventId}</td>
                      <td>{e.type}</td>
                      <td className="font-mono">{e.payload}</td>
                      <td>{e.eventTime}</td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          </div>
        </div>
      )}
    </div>
  )
}

export default function Incidents() {
  const { data } = usePolling('/api/incidents')
  const [showResolved, setShowResolved] = useState(false)
  const [selected, setSelected] = useState(null)
  const [error, setError] = useState(null)

  const all = data || []
  const rows = showResolved ? all : all.filter((i) => i.status !== 'RESOLVED')

  const act = async (id, action) => {
    try {
      const res = await fetch(`${API}/api/incidents/${id}/${action}`, { method: 'POST' })
      if (res.ok) {
        setError(null)
      } else {
        const body = await res.json().catch(() => ({}))
        setError(body.error || 'Action failed')
      }
    } catch {
      setError('Server unreachable')
    }
  }

  return (
    <section className="rounded-lg bg-white p-4 shadow">
      <div className="mb-3 flex items-center justify-between">
        <h2 className="text-lg font-semibold">Incidents ({rows.length})</h2>
        <label className="flex items-center gap-2 text-sm text-slate-600">
          <input type="checkbox" checked={showResolved} onChange={(e) => setShowResolved(e.target.checked)} />
          Show resolved
        </label>
      </div>
      {error && <div className="mb-2 rounded bg-red-100 p-2 text-sm text-red-800">{error}</div>}

      <div className="max-h-96 overflow-auto">
        <table className="w-full text-left text-sm">
          <thead className="text-slate-500">
            <tr>
              <th className="py-1">Incident</th>
              <th>Severity</th>
              <th>Status</th>
              <th>Count</th>
              <th>Opened</th>
              <th></th>
            </tr>
          </thead>
          <tbody>
            {rows.length === 0 && (
              <tr>
                <td colSpan="6" className="py-4 text-center text-slate-500">
                  No incidents to show.
                </td>
              </tr>
            )}
            {rows.map((i) => (
              <tr key={i.id} className="border-t">
                <td className="py-1.5">
                  <button onClick={() => setSelected(i.id)} className="text-left font-medium text-blue-700 hover:underline">
                    #{i.id} {i.title}
                  </button>
                </td>
                <td>
                  <Tag text={i.severity} styles={SEVERITY} />
                </td>
                <td>
                  <Tag text={i.status} styles={STATUS} />
                </td>
                <td>{i.occurrenceCount}</td>
                <td className="text-slate-600">{ago(i.openedAt)}</td>
                <td className="space-x-2 whitespace-nowrap text-right">
                  {i.status === 'OPEN' && (
                    <button
                      onClick={() => act(i.id, 'ack')}
                      className="rounded bg-blue-600 px-2 py-1 text-xs text-white hover:bg-blue-700"
                    >
                      Acknowledge
                    </button>
                  )}
                  {i.status !== 'RESOLVED' && (
                    <button
                      onClick={() => act(i.id, 'resolve')}
                      className="rounded bg-green-600 px-2 py-1 text-xs text-white hover:bg-green-700"
                    >
                      Resolve
                    </button>
                  )}
                </td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>

      {selected && <Detail id={selected} onClose={() => setSelected(null)} />}
    </section>
  )
}