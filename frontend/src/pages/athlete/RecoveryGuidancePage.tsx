import React, { useEffect, useState } from 'react'
import { Bar, BarChart, CartesianGrid, ResponsiveContainer, Tooltip, XAxis, YAxis } from 'recharts'
import { Activity, AlertTriangle, HeartPulse, ShieldAlert } from 'lucide-react'
import api from '../../api/client'

const LEVEL_STYLES: Record<string, string> = {
  LOW: 'bg-emerald-500/20 text-emerald-300 border-emerald-500/30',
  MODERATE: 'bg-amber-500/20 text-amber-300 border-amber-500/30',
  ELEVATED: 'bg-rose-500/20 text-rose-300 border-rose-500/30',
  INSUFFICIENT_DATA: 'bg-slate-700/40 text-slate-300 border-slate-600/40',
}

export default function RecoveryGuidancePage({ athleteId }: { athleteId?: number }) {
  const [data, setData] = useState<any>(null)
  const [form, setForm] = useState({
    rpeScore: 6,
    durationMinutes: 60,
    sorenessLevel: 2,
    fatigueLevel: 2,
    sleepHours: 7.5,
    notes: '',
  })
  const [saving, setSaving] = useState(false)
  const [msg, setMsg] = useState('')
  const [error, setError] = useState('')

  const load = () => {
    const q = athleteId ? `?athleteId=${athleteId}` : ''
    api.get(`/recovery/status${q}`).then((r) => setData(r.data)).catch(() => {})
  }

  useEffect(() => { load() }, [athleteId])

  const submitCheckIn = async (e: React.FormEvent) => {
    e.preventDefault()
    setSaving(true)
    setError('')
    setMsg('')
    try {
      const res = await api.post('/recovery/check-in', form)
      setData(res.data)
      setForm({ ...form, notes: '' })
      setMsg('Training load and recovery check-in saved.')
    } catch (err: any) {
      setError(err.response?.data?.error || 'Could not save check-in.')
    } finally {
      setSaving(false)
    }
  }

  if (!data) return <div className="card text-sm text-slate-400">Loading strain indicators and recovery guidance...</div>

  const chartData = [...(data.checkInHistory || [])]
    .slice(0, 7)
    .reverse()
    .map((h: any) => ({
      date: h.sessionDate,
      minutes: h.durationMinutes,
      soreness: h.sorenessLevel,
    }))

  return (
    <div className="space-y-6">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <div>
          <h1 className="text-2xl font-bold flex items-center gap-2">
            <HeartPulse className="w-6 h-6 text-cyan-400" /> Strain Indicators & Recovery Guidance
          </h1>
          <p className="text-sm text-slate-400">
            Non-diagnostic biomechanical workload proxies, soreness tracking, and pacing guidance for {data.athleteName}.
          </p>
        </div>
        <span className={`px-3 py-1 rounded-full text-xs font-bold border ${LEVEL_STYLES[data.overallStrainLevel] || LEVEL_STYLES.INSUFFICIENT_DATA}`}>
          Overall Strain: {data.overallStrainLevel.replace(/_/g, ' ')}
        </span>
      </div>

      {msg && <div className="p-3 rounded bg-emerald-500/15 border border-emerald-500/30 text-emerald-300 text-xs">{msg}</div>}
      {error && <div className="p-3 rounded bg-rose-500/15 border border-rose-500/30 text-rose-300 text-xs">{error}</div>}

      {/* Top Metrics */}
      <div className="grid grid-cols-2 lg:grid-cols-4 gap-4">
        <div className="card">
          <div className="text-xs text-slate-400">7-Day Logged Load</div>
          <div className="text-2xl font-bold mt-1">{data.acuteLoadMinutes7d ?? 0} min</div>
        </div>
        <div className="card">
          <div className="text-xs text-slate-400">Average RPE (1–10)</div>
          <div className="text-2xl font-bold mt-1">{data.avgRpe ?? 'N/A'}</div>
        </div>
        <div className="card">
          <div className="text-xs text-slate-400">Average Soreness (1–5)</div>
          <div className="text-2xl font-bold mt-1">{data.avgSoreness ?? 'N/A'}</div>
        </div>
        <div className="card">
          <div className="text-xs text-slate-400">Average Sleep</div>
          <div className="text-2xl font-bold mt-1 text-cyan-400">{data.avgSleepHours != null ? `${data.avgSleepHours} h` : 'N/A'}</div>
        </div>
      </div>

      {/* Strain Indicators */}
      <div className="grid grid-cols-1 md:grid-cols-3 gap-4">
        {(data.indicators || []).map((ind: any) => (
          <div key={ind.key} className="card space-y-2">
            <div className="flex items-center justify-between gap-2">
              <div className="text-xs font-semibold text-slate-200">{ind.label}</div>
              <span className={`px-2 py-0.5 rounded-full text-[11px] font-semibold border ${LEVEL_STYLES[ind.level] || LEVEL_STYLES.INSUFFICIENT_DATA}`}>
                {ind.level.replace(/_/g, ' ')}
              </span>
            </div>
            <div className="font-mono text-sm text-cyan-300">{ind.measured_value}</div>
            <p className="text-xs text-slate-400">{ind.detail}</p>
          </div>
        ))}
      </div>

      <div className="grid grid-cols-1 lg:grid-cols-2 gap-6">
        {/* Recovery Guidance */}
        <div className="card space-y-3">
          <h2 className="font-semibold flex items-center gap-2"><Activity className="w-4 h-4 text-emerald-400" /> Recommended Recovery & Pacing Guidance</h2>
          <div className="space-y-2.5">
            {(data.recoveryGuidance || []).map((g: any, idx: number) => (
              <div key={idx} className="bg-slate-950 border border-slate-800 rounded-lg p-3 text-xs space-y-1">
                <div className="text-[11px] font-semibold text-cyan-400 uppercase">{g.category.replace(/_/g, ' ')}</div>
                <div className="font-semibold text-slate-100">{g.title}</div>
                <div className="text-slate-300">{g.action}</div>
              </div>
            ))}
          </div>
        </div>

        {/* Daily Check-In Form (Athlete only) */}
        {!athleteId ? (
          <form onSubmit={submitCheckIn} className="card space-y-3">
            <h2 className="font-semibold">Log Daily Training Load & Recovery Check-In</h2>
            <div className="grid grid-cols-2 gap-3 text-xs">
              <div>
                <label className="block text-slate-300 mb-1">Session Duration (min)</label>
                <input type="number" min={1} max={600} required value={form.durationMinutes} onChange={(e) => setForm({ ...form, durationMinutes: Number(e.target.value) })} className="input-field" />
              </div>
              <div>
                <label className="block text-slate-300 mb-1">Effort RPE (1–10)</label>
                <input type="number" min={1} max={10} required value={form.rpeScore} onChange={(e) => setForm({ ...form, rpeScore: Number(e.target.value) })} className="input-field" />
              </div>
              <div>
                <label className="block text-slate-300 mb-1">Muscle Soreness (1–5)</label>
                <input type="number" min={1} max={5} required value={form.sorenessLevel} onChange={(e) => setForm({ ...form, sorenessLevel: Number(e.target.value) })} className="input-field" />
              </div>
              <div>
                <label className="block text-slate-300 mb-1">Fatigue Level (1–5)</label>
                <input type="number" min={1} max={5} required value={form.fatigueLevel} onChange={(e) => setForm({ ...form, fatigueLevel: Number(e.target.value) })} className="input-field" />
              </div>
              <div className="col-span-2">
                <label className="block text-slate-300 mb-1">Sleep Last Night (hours)</label>
                <input type="number" step="0.5" min={0} max={24} value={form.sleepHours} onChange={(e) => setForm({ ...form, sleepHours: Number(e.target.value) })} className="input-field" />
              </div>
              <div className="col-span-2">
                <label className="block text-slate-300 mb-1">Notes</label>
                <input value={form.notes} onChange={(e) => setForm({ ...form, notes: e.target.value })} placeholder="e.g. Heavy lower-body net session" className="input-field" />
              </div>
            </div>
            <button type="submit" disabled={saving} className="btn-primary text-xs">
              {saving ? 'Saving...' : 'Save Check-In & Update Strain Status'}
            </button>
          </form>
        ) : (
          <div className="card space-y-3">
            <h2 className="font-semibold">Recent Load & Recovery Check-Ins</h2>
            {chartData.length > 0 ? (
              <div className="h-56">
                <ResponsiveContainer width="100%" height="100%">
                  <BarChart data={chartData}>
                    <CartesianGrid strokeDasharray="3 3" stroke="#1e293b" />
                    <XAxis dataKey="date" stroke="#94a3b8" fontSize={11} />
                    <YAxis stroke="#94a3b8" fontSize={11} />
                    <Tooltip contentStyle={{ backgroundColor: '#0f172a', borderColor: '#334155' }} />
                    <Bar dataKey="minutes" fill="#22d3ee" radius={[4, 4, 0, 0]} />
                  </BarChart>
                </ResponsiveContainer>
              </div>
            ) : (
              <p className="text-xs text-slate-400">No training load check-ins recorded yet.</p>
            )}
          </div>
        )}
      </div>

      {!athleteId && chartData.length > 0 && (
        <div className="card space-y-3">
          <h3 className="font-semibold text-sm">7-Day Training Load History</h3>
          <div className="h-52">
            <ResponsiveContainer width="100%" height="100%">
              <BarChart data={chartData}>
                <CartesianGrid strokeDasharray="3 3" stroke="#1e293b" />
                <XAxis dataKey="date" stroke="#94a3b8" fontSize={11} />
                <YAxis stroke="#94a3b8" fontSize={11} />
                <Tooltip contentStyle={{ backgroundColor: '#0f172a', borderColor: '#334155' }} />
                <Bar dataKey="minutes" fill="#22d3ee" radius={[4, 4, 0, 0]} />
              </BarChart>
            </ResponsiveContainer>
          </div>
        </div>
      )}

      <div className="card bg-amber-950/20 border-amber-800/40 text-xs text-slate-300 flex items-start gap-2">
        <ShieldAlert className="w-4 h-4 text-amber-400 shrink-0 mt-0.5" />
        <div>
          <span className="font-semibold text-amber-300">Non-Medical Disclosure: </span>
          {data.disclaimer}
        </div>
      </div>
    </div>
  )
}
