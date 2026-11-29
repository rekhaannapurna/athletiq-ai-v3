import React, { useEffect, useState } from 'react'
import { Activity, Monitor, Settings, ShieldCheck, Sliders, Users } from 'lucide-react'
import api from '../../api/client'

export default function AdminWorkspace({ section }: { section: string }) {
  const [users, setUsers] = useState<any[]>([])
  const [assignments, setAssignments] = useState<any[]>([])
  const [sports, setSports] = useState<any[]>([])
  const [rules, setRules] = useState<any[]>([])
  const [monitoring, setMonitoring] = useState<any>(null)
  const [assignForm, setAssignForm] = useState({ coachId: '', athleteId: '' })
  const [sportForm, setSportForm] = useState({ sportName: '', description: '' })
  const [activityForm, setActivityForm] = useState({ sportId: '1', activityName: '', analysisType: 'FUTURE_MODULE', isImplemented: false })
  const [activitiesBySport, setActivitiesBySport] = useState<Record<number, any[]>>({})
  const [msg, setMsg] = useState('')

  const loadAll = () => {
    api.get('/admin/users').then((r) => setUsers(r.data)).catch(() => {})
    api.get('/admin/assignments').then((r) => setAssignments(r.data)).catch(() => {})
    api.get('/sports').then((r) => {
      setSports(r.data)
      r.data.forEach((s: any) => {
        api.get(`/sports/${s.sportId}/activities`).then((ar) => {
          setActivitiesBySport((prev) => ({ ...prev, [s.sportId]: ar.data }))
        }).catch(() => {})
      })
    }).catch(() => {})
    api.get('/admin/rules').then((r) => setRules(r.data)).catch(() => {})
    api.get('/admin/monitoring').then((r) => setMonitoring(r.data)).catch(() => {})
  }

  useEffect(() => { loadAll() }, [section])

  const toggleUser = async (userId: number, current: boolean) => {
    await api.patch(`/admin/users/${userId}/status`, { isActive: !current })
    loadAll()
  }

  const createAssignment = async (e: React.FormEvent) => {
    e.preventDefault()
    await api.post('/admin/assignments', { coachId: Number(assignForm.coachId), athleteId: Number(assignForm.athleteId) })
    setMsg('Coach assigned to athlete.')
    loadAll()
  }

  const updateRule = async (rule: any) => {
    await api.put(`/admin/rules/${rule.ruleId}`, {
      targetMin: rule.targetMin,
      targetMax: rule.targetMax,
      ruleSource: rule.ruleSource,
      isActive: rule.isActive,
    })
    setMsg(`Updated rule ${rule.metricName}. Past reports remain protected by snapshots.`)
    loadAll()
  }

  const runBenchmark = async () => {
    const { data } = await api.post('/admin/evaluation/run', { videoPaths: [] })
    setMsg(`Benchmark completed: MAE = ${data.jointAngleMaeDeg} deg on ${data.datasetName}`)
    loadAll()
  }

  const coaches = users.filter((u) => u.coachId)
  const athletes = users.filter((u) => u.athleteId)

  return (
    <div className="space-y-6">
      <div>
        <h1 className="text-2xl font-bold capitalize">Admin — {section.replace('-', ' ')}</h1>
        <p className="text-sm text-slate-400">Manage users, coach assignments, sports modules, evaluation rules, and AI reliability.</p>
      </div>

      {msg && <div className="p-3 rounded bg-emerald-500/15 border border-emerald-500/30 text-emerald-300 text-xs">{msg}</div>}

      {(section === 'overview' || section === 'monitoring' || section === 'ai-processing') && monitoring && (
        <div className="space-y-4">
          <div className="grid grid-cols-2 lg:grid-cols-5 gap-3">
            <div className="card"><div className="text-xs text-slate-400">Users</div><div className="text-2xl font-bold">{monitoring.totalUsers}</div></div>
            <div className="card"><div className="text-xs text-slate-400">Total Analyses</div><div className="text-2xl font-bold">{monitoring.totalAnalyses}</div></div>
            <div className="card"><div className="text-xs text-slate-400">Completed</div><div className="text-2xl font-bold text-emerald-400">{monitoring.completedAnalyses}</div></div>
            <div className="card"><div className="text-xs text-slate-400">Failed</div><div className="text-2xl font-bold text-rose-400">{monitoring.failedAnalyses}</div></div>
            <div className="card"><div className="text-xs text-slate-400">AI Service</div><div className="text-2xl font-bold text-cyan-400">{monitoring.aiServiceStatus}</div></div>
          </div>

          <div className="card space-y-3">
            <div className="flex items-center justify-between">
              <h2 className="font-semibold flex items-center gap-2"><Monitor className="w-4 h-4 text-cyan-400" /> AI Accuracy Evaluation & Processing Logs</h2>
              <button onClick={runBenchmark} className="btn-primary text-xs">Run Reference MAE Benchmark</button>
            </div>
            {(monitoring.evaluationRuns || []).length > 0 && (
              <div className="space-y-1.5 text-xs">
                {monitoring.evaluationRuns.slice(0, 5).map((r: any) => (
                  <div key={r.evalRunId} className="bg-slate-950 p-2.5 rounded border border-slate-800 flex justify-between">
                    <span>{r.datasetName}</span>
                    <span className="font-mono text-cyan-300">Joint Angle MAE: {r.jointAngleMaeDeg}°</span>
                  </div>
                ))}
              </div>
            )}
            <div className="overflow-x-auto">
              <div className="text-xs font-semibold text-slate-300 mb-1.5">Recent Analysis Jobs</div>
              <table className="w-full text-xs text-left">
                <thead>
                  <tr className="border-b border-slate-800 text-slate-400">
                    <th className="py-1.5">ID</th><th>Athlete</th><th>Activity</th><th>Status</th><th>Retries</th><th>Time (ms)</th>
                  </tr>
                </thead>
                <tbody>
                  {(monitoring.recentAnalyses || []).map((a: any) => (
                    <tr key={a.analysisId} className="border-b border-slate-800/50">
                      <td className="py-1.5 font-mono">#{a.analysisId}</td>
                      <td>{a.athleteName}</td>
                      <td>{a.activity}</td>
                      <td>{a.status}</td>
                      <td>{a.retryCount}</td>
                      <td className="font-mono">{a.processingTimeMs}</td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
            <div className="space-y-1.5 max-h-56 overflow-y-auto text-xs">
              <div className="font-semibold text-slate-300">Job Retry & Error Audit Logs</div>
              {(monitoring.recentJobLogs || []).map((l: any) => (
                <div key={l.logId} className="bg-slate-950 p-2 rounded border border-slate-800 flex justify-between gap-2">
                  <span>Analysis #{l.analysisId} (Attempt {l.attemptNumber}) — {l.status}</span>
                  <span className="text-slate-400 truncate">{l.message}</span>
                </div>
              ))}
            </div>
          </div>
        </div>
      )}

      {(section === 'users' || section === 'overview') && (
        <div className="card overflow-x-auto space-y-3">
          <h2 className="font-semibold flex items-center gap-2"><Users className="w-4 h-4 text-cyan-400" /> User Management</h2>
          <table className="w-full text-xs text-left">
            <thead>
              <tr className="border-b border-slate-800 text-slate-400">
                <th className="py-2">Name</th><th>Email</th><th>Role</th><th>Status</th><th>Action</th>
              </tr>
            </thead>
            <tbody>
              {users.map((u) => (
                <tr key={u.userId} className="border-b border-slate-800/60">
                  <td className="py-2 font-medium">{u.fullName}</td>
                  <td>{u.email}</td>
                  <td>{u.role}</td>
                  <td>{u.isActive ? 'Active' : 'Disabled'}</td>
                  <td>
                    <button onClick={() => toggleUser(u.userId, u.isActive)} className="btn-secondary text-[11px] py-1 px-2">
                      {u.isActive ? 'Deactivate' : 'Activate'}
                    </button>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}

      {(section === 'assignments' || section === 'overview') && (
        <div className="card space-y-3">
          <h2 className="font-semibold flex items-center gap-2"><ShieldCheck className="w-4 h-4 text-cyan-400" /> Coach-Athlete Assignments</h2>
          <form onSubmit={createAssignment} className="flex flex-wrap gap-2">
            <select value={assignForm.coachId} onChange={(e) => setAssignForm({ ...assignForm, coachId: e.target.value })} className="input-field max-w-xs" required>
              <option value="">Select Coach</option>
              {coaches.map((c) => <option key={c.coachId} value={c.coachId}>{c.fullName}</option>)}
            </select>
            <select value={assignForm.athleteId} onChange={(e) => setAssignForm({ ...assignForm, athleteId: e.target.value })} className="input-field max-w-xs" required>
              <option value="">Select Athlete</option>
              {athletes.map((a) => <option key={a.athleteId} value={a.athleteId}>{a.fullName}</option>)}
            </select>
            <button type="submit" className="btn-primary text-xs">Assign Coach</button>
          </form>
          <div className="space-y-1.5 text-xs">
            {assignments.map((a) => (
              <div key={a.assignmentId} className="flex justify-between bg-slate-950 p-2.5 rounded border border-slate-800">
                <span>Coach <strong>{a.coachName}</strong> → Athlete <strong>{a.athleteName}</strong></span>
                <button onClick={() => api.delete(`/admin/assignments/${a.assignmentId}`).then(loadAll)} className="text-rose-400 hover:underline">Remove</button>
              </div>
            ))}
          </div>
        </div>
      )}

      {section === 'sports' && (
        <div className="card space-y-4">
          <h2 className="font-semibold flex items-center gap-2"><Settings className="w-4 h-4 text-cyan-400" /> Sports & Configurable Activity Modules</h2>
          <form
            onSubmit={async (e) => {
              e.preventDefault()
              await api.post('/admin/sports', sportForm)
              setSportForm({ sportName: '', description: '' })
              setMsg('Sport module added.')
              loadAll()
            }}
            className="flex flex-wrap gap-2"
          >
            <input required value={sportForm.sportName} onChange={(e) => setSportForm({ ...sportForm, sportName: e.target.value })} placeholder="Sport name" className="input-field max-w-xs" />
            <input value={sportForm.description} onChange={(e) => setSportForm({ ...sportForm, description: e.target.value })} placeholder="Description" className="input-field max-w-sm" />
            <button type="submit" className="btn-primary text-xs">Add Sport Module</button>
          </form>

          <form
            onSubmit={async (e) => {
              e.preventDefault()
              await api.post('/admin/activities', {
                sportId: Number(activityForm.sportId),
                activityName: activityForm.activityName,
                analysisType: activityForm.analysisType,
                isImplemented: activityForm.isImplemented,
              })
              setActivityForm({ ...activityForm, activityName: '' })
              setMsg('Activity module added.')
              loadAll()
            }}
            className="flex flex-wrap gap-2 pt-2 border-t border-slate-800"
          >
            <select value={activityForm.sportId} onChange={(e) => setActivityForm({ ...activityForm, sportId: e.target.value })} className="input-field max-w-[180px]">
              {sports.map((s) => <option key={s.sportId} value={s.sportId}>{s.sportName}</option>)}
            </select>
            <input required value={activityForm.activityName} onChange={(e) => setActivityForm({ ...activityForm, activityName: e.target.value })} placeholder="Activity name (e.g. Bowling)" className="input-field max-w-xs" />
            <button type="submit" className="btn-secondary text-xs">Add Activity Module</button>
          </form>

          <div className="grid grid-cols-1 md:grid-cols-2 gap-2.5 text-xs">
            {sports.map((s) => (
              <div key={s.sportId} className="bg-slate-950 p-3 rounded border border-slate-800 space-y-1.5">
                <div className="font-semibold text-cyan-300">{s.sportName}</div>
                <div className="text-slate-400">{s.description}</div>
                <div className="flex flex-wrap gap-1.5 pt-1">
                  {(activitiesBySport[s.sportId] || []).map((act: any) => (
                    <span key={act.activityId} className={`px-2 py-0.5 rounded text-[11px] ${act.isImplemented ? 'bg-emerald-500/20 text-emerald-300' : 'bg-slate-800 text-slate-400'}`}>
                      {act.activityName} ({act.isImplemented ? 'Validated' : 'Future'})
                    </span>
                  ))}
                </div>
              </div>
            ))}
          </div>
        </div>
      )}

      {(section === 'rules' || section === 'overview') && (
        <div className="card space-y-3">
          <h2 className="font-semibold flex items-center gap-2"><Sliders className="w-4 h-4 text-cyan-400" /> Configurable Evaluation Rules & Thresholds</h2>
          <div className="space-y-2.5">
            {rules.map((r, idx) => (
              <div key={r.ruleId} className="bg-slate-950 border border-slate-800 rounded-lg p-3 text-xs space-y-2">
                <div className="flex flex-wrap items-center justify-between gap-2">
                  <span className="font-semibold text-cyan-300">{r.metricLabel} ({r.unit})</span>
                  <span className="text-slate-400 font-mono">{r.metricName}</span>
                </div>
                <div className="text-slate-400">Source: {r.ruleSource}</div>
                <div className="flex flex-wrap items-center gap-2">
                  <label className="text-slate-400">Min:</label>
                  <input
                    type="number"
                    step="0.01"
                    value={r.targetMin}
                    onChange={(e) => {
                      const next = [...rules]
                      next[idx] = { ...r, targetMin: Number(e.target.value) }
                      setRules(next)
                    }}
                    className="input-field w-28 text-xs"
                  />
                  <label className="text-slate-400">Max:</label>
                  <input
                    type="number"
                    step="0.01"
                    value={r.targetMax}
                    onChange={(e) => {
                      const next = [...rules]
                      next[idx] = { ...r, targetMax: Number(e.target.value) }
                      setRules(next)
                    }}
                    className="input-field w-28 text-xs"
                  />
                  <button onClick={() => updateRule(rules[idx])} className="btn-primary text-xs">Save Threshold</button>
                </div>
              </div>
            ))}
          </div>
        </div>
      )}
    </div>
  )
}
