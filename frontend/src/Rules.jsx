import { useState } from 'react'
import usePolling from './usePolling'

const API = import.meta.env.VITE_API_URL || 'http://localhost:8080'

const EMPTY = {
  name: '',
  type: 'THRESHOLD',
  eventType: '',
  fieldName: '',
  operator: 'GT',
  threshold: '',
  durationSec: '',
  severity: 'MEDIUM',
  operatorName: '',
}

function describe(r) {
  if (r.type === 'THRESHOLD') return `${r.eventType || 'any event'}: ${r.fieldName} ${r.operator} ${r.threshold}`
  if (r.type === 'EVENT_TYPE') return `event type = ${r.eventType}`
  return `no data for more than ${r.durationSec}s`
}

const inputClass = 'w-full rounded border border-slate-300 px-2 py-1 text-sm'

function Field({ label, children }) {
  return (
    <label className="block text-xs font-medium text-slate-600">
      {label}
      <div className="mt-1">{children}</div>
    </label>
  )
}

export default function Rules() {
  const { data } = usePolling('/api/rules', 3000)
  const [form, setForm] = useState(EMPTY)
  const [error, setError] = useState(null)
  const [message, setMessage] = useState(null)

  const set = (key) => (e) => setForm({ ...form, [key]: e.target.value })

  const toggle = async (rule) => {
    try {
      await fetch(`${API}/api/rules/${rule.id}/enabled/${!rule.enabled}`, { method: 'PATCH' })
    } catch {
      setError('Server unreachable')
    }
  }

  const create = async (e) => {
    e.preventDefault()
    setError(null)
    setMessage(null)
    const body = {
      name: form.name,
      type: form.type,
      eventType: form.eventType || null,
      fieldName: form.type === 'THRESHOLD' ? form.fieldName || null : null,
      operator: form.type === 'THRESHOLD' ? form.operator : null,
      threshold: form.type === 'THRESHOLD' && form.threshold !== '' ? Number(form.threshold) : null,
      durationSec: form.type === 'HEARTBEAT_MISSING' && form.durationSec !== '' ? Number(form.durationSec) : null,
      severity: form.severity,
      operatorName: form.operatorName || null,
    }
    try {
      const res = await fetch(`${API}/api/rules`, {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify(body),
      })
      if (res.status === 201) {
        setForm(EMPTY)
        setMessage('Rule created.')
      } else {
        const err = await res.json().catch(() => ({}))
        setError(err.error || 'Could not create the rule')
      }
    } catch {
      setError('Server unreachable')
    }
  }

  return (
    <section className="rounded-lg bg-white p-4 shadow">
      <h2 className="mb-3 text-lg font-semibold">Rules</h2>

      <div className="max-h-64 overflow-auto">
        <table className="w-full text-left text-sm">
          <thead className="text-slate-500">
            <tr>
              <th className="py-1">Name</th>
              <th>Type</th>
              <th>Condition</th>
              <th>Severity</th>
              <th>Notify</th>
              <th>Enabled</th>
            </tr>
          </thead>
          <tbody>
            {(data || []).map((r) => (
              <tr key={r.id} className="border-t">
                <td className="py-1.5 font-medium">{r.name}</td>
                <td>{r.type}</td>
                <td className="text-slate-600">{describe(r)}</td>
                <td>{r.severity}</td>
                <td>{r.operatorName || '–'}</td>
                <td>
                  <button
                    onClick={() => toggle(r)}
                    className={`rounded px-2 py-0.5 text-xs font-medium ${
                      r.enabled ? 'bg-green-100 text-green-800' : 'bg-slate-200 text-slate-600'
                    }`}
                  >
                    {r.enabled ? 'ON' : 'OFF'}
                  </button>
                </td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>

      <form onSubmit={create} className="mt-4 rounded border border-slate-200 bg-slate-50 p-3">
        <h3 className="mb-2 text-sm font-semibold">Create a rule</h3>
        <div className="grid grid-cols-2 gap-3 md:grid-cols-4">
          <Field label="Name">
            <input className={inputClass} value={form.name} onChange={set('name')} required />
          </Field>
          <Field label="Type">
            <select className={inputClass} value={form.type} onChange={set('type')}>
              <option value="THRESHOLD">THRESHOLD</option>
              <option value="EVENT_TYPE">EVENT_TYPE</option>
              <option value="HEARTBEAT_MISSING">HEARTBEAT_MISSING</option>
            </select>
          </Field>
          <Field label="Severity">
            <select className={inputClass} value={form.severity} onChange={set('severity')}>
              <option>LOW</option>
              <option>MEDIUM</option>
              <option>HIGH</option>
              <option>CRITICAL</option>
            </select>
          </Field>
          <Field label="Notify operator">
            <input className={inputClass} value={form.operatorName} onChange={set('operatorName')} />
          </Field>

          {form.type !== 'HEARTBEAT_MISSING' && (
            <Field label="Event type">
              <input
                className={inputClass}
                value={form.eventType}
                onChange={set('eventType')}
                placeholder="e.g. temperature"
              />
            </Field>
          )}
          {form.type === 'THRESHOLD' && (
            <>
              <Field label="Payload field">
                <input
                  className={inputClass}
                  value={form.fieldName}
                  onChange={set('fieldName')}
                  placeholder="e.g. temperature"
                />
              </Field>
              <Field label="Operator">
                <select className={inputClass} value={form.operator} onChange={set('operator')}>
                  <option value="GT">GT (&gt;)</option>
                  <option value="GTE">GTE (&gt;=)</option>
                  <option value="LT">LT (&lt;)</option>
                  <option value="LTE">LTE (&lt;=)</option>
                  <option value="EQ">EQ (=)</option>
                </select>
              </Field>
              <Field label="Threshold">
                <input
                  className={inputClass}
                  type="number"
                  step="any"
                  value={form.threshold}
                  onChange={set('threshold')}
                />
              </Field>
            </>
          )}
          {form.type === 'HEARTBEAT_MISSING' && (
            <Field label="Silent for (seconds)">
              <input
                className={inputClass}
                type="number"
                value={form.durationSec}
                onChange={set('durationSec')}
              />
            </Field>
          )}
        </div>

        {error && <div className="mt-3 rounded bg-red-100 p-2 text-sm text-red-800">{error}</div>}
        {message && <div className="mt-3 rounded bg-green-100 p-2 text-sm text-green-800">{message}</div>}

        <button type="submit" className="mt-3 rounded bg-slate-900 px-3 py-1.5 text-sm text-white hover:bg-slate-700">
          Create rule
        </button>
      </form>
    </section>
  )
}