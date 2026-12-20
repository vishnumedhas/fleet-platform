import usePolling from './usePolling'
import Incidents from './Incidents'
import Rules from './Rules'

const CARDS = [
  { key: 'eventsLastMinute', label: 'Events (last minute)' },
  { key: 'openIncidents', label: 'Open incidents' },
  { key: 'backlogPending', label: 'Backlog (pending)' },
  { key: 'devicesOnline', label: 'Devices online' },
  { key: 'devicesOffline', label: 'Devices offline' },
  { key: 'eventsDead', label: 'Dead events' },
  { key: 'notificationsPending', label: 'Notifications pending' },
  { key: 'notificationsFailed', label: 'Notifications failed' },
]

function ago(iso) {
  if (!iso) return 'never'
  const s = Math.max(0, Math.round((Date.now() - new Date(iso).getTime()) / 1000))
  if (s < 60) return s + 's ago'
  if (s < 3600) return Math.floor(s / 60) + 'm ago'
  if (s < 86400) return Math.floor(s / 3600) + 'h ago'
  return Math.floor(s / 86400) + 'd ago'
}

function Badge({ text, color }) {
  const colors = {
    green: 'bg-green-100 text-green-800',
    red: 'bg-red-100 text-red-800',
    gray: 'bg-slate-200 text-slate-700',
    amber: 'bg-amber-100 text-amber-800',
  }
  return <span className={`rounded px-2 py-0.5 text-xs font-medium ${colors[color]}`}>{text}</span>
}

function eventColor(status) {
  if (status === 'PROCESSED') return 'green'
  if (status === 'DEAD') return 'red'
  return 'amber'
}

export default function App() {
  const stats = usePolling('/api/stats')
  const devices = usePolling('/api/devices')
  const events = usePolling('/api/events/recent')

  const connected = stats.ok && devices.ok && events.ok

  return (
    <div className="min-h-screen bg-slate-100 text-slate-900">
      {!connected && (
        <div className="bg-amber-500 px-4 py-2 text-center text-sm font-medium text-white">
          Connection lost. Reconnecting…
        </div>
      )}
      <header className="bg-slate-900 px-6 py-4 text-white">
        <h1 className="text-xl font-semibold">Fleet Monitoring Dashboard</h1>
      </header>

      <main className="mx-auto max-w-6xl space-y-6 p-6">
        <section className="grid grid-cols-2 gap-4 md:grid-cols-4">
          {CARDS.map((c) => (
            <div key={c.key} className="rounded-lg bg-white p-4 shadow">
              <div className="text-sm text-slate-500">{c.label}</div>
              <div className="mt-1 text-3xl font-bold">{stats.data ? stats.data[c.key] : '–'}</div>
            </div>
          ))}
        </section>

        <Incidents />

        <div className="grid gap-6 lg:grid-cols-2">
          <section className="rounded-lg bg-white p-4 shadow">
            <h2 className="mb-3 text-lg font-semibold">Devices</h2>
            <div className="max-h-96 overflow-auto">
              <table className="w-full text-left text-sm">
                <thead className="text-slate-500">
                  <tr>
                    <th className="py-1">Device</th>
                    <th>Status</th>
                    <th>Last seen</th>
                  </tr>
                </thead>
                <tbody>
                  {(devices.data || []).map((d) => (
                    <tr key={d.id} className="border-t">
                      <td className="py-1.5">
                        <div className="font-medium">{d.id}</div>
                        <div className="text-xs text-slate-500">{d.name}</div>
                      </td>
                      <td>
                        <Badge
                          text={d.status}
                          color={d.status === 'ONLINE' ? 'green' : d.status === 'OFFLINE' ? 'red' : 'gray'}
                        />
                      </td>
                      <td className="text-slate-600">{ago(d.lastSeenAt)}</td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          </section>

          <section className="rounded-lg bg-white p-4 shadow">
            <h2 className="mb-3 text-lg font-semibold">Live events</h2>
            <div className="max-h-96 overflow-auto">
              <table className="w-full text-left text-sm">
                <thead className="text-slate-500">
                  <tr>
                    <th className="py-1">Device</th>
                    <th>Type</th>
                    <th>Payload</th>
                    <th>Status</th>
                  </tr>
                </thead>
                <tbody>
                  {(events.data || []).map((e) => (
                    <tr key={e.id} className="border-t">
                      <td className="py-1.5">{e.deviceId}</td>
                      <td>{e.type}</td>
                      <td className="max-w-40 truncate font-mono text-xs text-slate-600">{e.payload}</td>
                      <td>
                        <Badge text={e.status} color={eventColor(e.status)} />
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          </section>
        </div>

        <Rules />
      </main>
    </div>
  )
}