import React, { useEffect, useState } from 'react'
import { Link } from 'react-router-dom'
import { Activity, Bot, CheckCircle2, Dna, FlaskConical, Upload } from 'lucide-react'
import api from '../../api/client'

export default function AthleteOverview() {
  const [summary, setSummary] = useState<any>(null)
  const [dna, setDna] = useState<any>(null)
  const [experiments, setExperiments] = useState<any[]>([])
  const [timeline, setTimeline] = useState<any[]>([])
  const [verifications, setVerifications] = useState<any[]>([])
  const [recovery, setRecovery] = useState<any>(null)
  const [quickQ, setQuickQ] = useState('')
  const [quickA, setQuickA] = useState<any>(null)
  const [quickErr, setQuickErr] = useState('')

  useEffect(() => {
    api.get('/progress/summary').then((r) => setSummary(r.data)).catch(() => {})
    api.get('/movement-dna').then((r) => setDna(r.data)).catch(() => {})
    api.get('/change-lab/experiments').then((r) => setExperiments(r.data)).catch(() => {})
    api.get('/timeline').then((r) => setTimeline(r.data)).catch(() => {})
    api.get('/recovery/status').then((r) => setRecovery(r.data)).catch(() => {})
    api.get('/users/profile').then((prof) => {
      if (prof.data.athleteId) {
        api.get(`/coach/verifications?athleteId=${prof.data.athleteId}`).then((v) => setVerifications(v.data)).catch(() => {})
      }
    }).catch(() => {})
  }, [])

  const askQuick = async (e: React.FormEvent) => {
    e.preventDefault()
    if (!quickQ.trim()) return
    setQuickErr('')
    try {
      const { data } = await api.post('/companion/ask', { question: quickQ })
      setQuickA(data)
    } catch (err: any) {
      setQuickErr(err.response?.data?.error || 'Could not query AI companion.')
    }
  }

  const activeExp = experiments.find((e) => e.status !== 'EVALUATED') || experiments[0]

  return (
    <div className="space-y-6">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <div>
          <h1 className="text-2xl font-bold">Athlete Performance Intelligence</h1>
          <p className="text-sm text-slate-400">Your Movement DNA, Change Lab experiments, and verified coaching feedback.</p>
        </div>
        <Link to="/athlete/new-analysis" className="btn-primary">
          <Upload className="w-4 h-4" />
          <span>New Video Analysis</span>
        </Link>
      </div>

      {/* Top KPI Grid */}
      <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-4">
        <div className="card">
          <div className="text-xs text-slate-400">Completed Analyses</div>
          <div className="text-3xl font-bold mt-1">{summary?.completedAnalyses ?? 0}</div>
          <div className="text-xs text-slate-500 mt-1">Total submitted: {summary?.totalAnalyses ?? 0}</div>
        </div>
        <div className="card">
          <div className="text-xs text-slate-400">Consistency Index (Summary)</div>
          <div className="text-3xl font-bold text-cyan-400 mt-1">
            {dna?.overallConsistencyScore != null ? `${dna.overallConsistencyScore}` : 'N/A'}
          </div>
          <div className="text-xs text-slate-500 mt-1">Repeatability across sessions (not correctness)</div>
        </div>
        <div className="card">
          <div className="text-xs text-slate-400">Active Focus / Experiment</div>
          <div className="text-sm font-semibold mt-2 text-emerald-400">
            {activeExp ? activeExp.focusAreaTitle : 'No active experiment'}
          </div>
          <div className="text-xs text-slate-500 mt-1">{activeExp ? activeExp.status : 'Start in Change Lab'}</div>
        </div>
        <div className="card">
          <div className="text-xs text-slate-400">Strain & Recovery Status</div>
          <div className="text-xl font-bold mt-2 text-cyan-400">
            {recovery?.overallStrainLevel ? recovery.overallStrainLevel.replace(/_/g, ' ') : 'No Data'}
          </div>
          <div className="text-xs text-slate-500 mt-1">
            <Link to="/athlete/recovery" className="text-cyan-400 hover:underline">Open Recovery & Load →</Link>
          </div>
        </div>
      </div>

      <div className="grid grid-cols-1 lg:grid-cols-2 gap-6">
        {/* Latest Analysis & Movement DNA Preview */}
        <div className="card space-y-3">
          <div className="flex items-center justify-between">
            <h2 className="font-semibold flex items-center gap-2"><Dna className="w-4 h-4 text-cyan-400" /> Movement DNA Highlights</h2>
            <Link to="/athlete/movement-dna" className="text-xs text-cyan-400 hover:underline">Open Dashboard →</Link>
          </div>
          {dna?.observedPatterns?.length ? (
            <ul className="space-y-2 text-sm text-slate-300">
              {dna.observedPatterns.map((p: string, i: number) => (
                <li key={i} className="bg-slate-950 border border-slate-800 rounded-lg px-3 py-2 text-xs">{p}</li>
              ))}
            </ul>
          ) : (
            <p className="text-sm text-slate-400">Complete at least 2 reliable cricket batting analyses to reveal longitudinal movement patterns.</p>
          )}
          {summary?.latestAnalysisId && (
            <div className="pt-2 border-t border-slate-800 flex items-center justify-between text-xs">
              <span className="text-slate-400">Latest Session #{summary.latestAnalysisId}</span>
              <Link to={`/athlete/analysis/${summary.latestAnalysisId}`} className="text-cyan-400 hover:underline">
                Open Replay & Confidence Map →
              </Link>
            </div>
          )}
        </div>

        {/* Grounded AI Companion Quick Widget */}
        <div className="card space-y-3">
          <div className="flex items-center justify-between">
            <h2 className="font-semibold flex items-center gap-2"><Bot className="w-4 h-4 text-cyan-400" /> Personal AI Training Companion</h2>
            <Link to="/athlete/companion" className="text-xs text-cyan-400 hover:underline">Full Chat →</Link>
          </div>
          <form onSubmit={askQuick} className="flex gap-2">
            <input
              value={quickQ}
              onChange={(e) => setQuickQ(e.target.value)}
              placeholder="Ask e.g. 'Which measurement should I focus on?'"
              className="input-field"
            />
            <button type="submit" className="btn-primary">Ask</button>
          </form>
          {quickErr && <div className="text-xs text-rose-400">{quickErr}</div>}
          {quickA && (
            <div className="bg-slate-950 border border-slate-800 rounded-lg p-3 text-xs space-y-1.5">
              <p className="whitespace-pre-line text-slate-200">{quickA.answer}</p>
              {quickA.citations?.length > 0 && (
                <div className="text-cyan-400">
                  Cited records: {quickA.citations.map((c: any) => `#${c.analysis_id || c.experiment_id}`).join(', ')}
                </div>
              )}
            </div>
          )}
        </div>
      </div>

      {/* Growth Timeline & Coach Verification History */}
      <div className="grid grid-cols-1 lg:grid-cols-2 gap-6">
        <div className="card space-y-3">
          <div className="flex items-center justify-between">
            <h2 className="font-semibold flex items-center gap-2"><Activity className="w-4 h-4 text-cyan-400" /> Recent Growth Timeline</h2>
            <Link to="/athlete/timeline" className="text-xs text-cyan-400 hover:underline">View All →</Link>
          </div>
          {timeline.length === 0 ? (
            <p className="text-sm text-slate-400">No milestones yet.</p>
          ) : (
            <div className="space-y-2">
              {timeline.slice(0, 4).map((m) => (
                <div key={m.milestoneId} className="p-2.5 bg-slate-950 border border-slate-800 rounded-lg text-xs">
                  <div className="font-semibold text-slate-200">{m.title}</div>
                  <div className="text-slate-400 mt-0.5">{m.description}</div>
                </div>
              ))}
            </div>
          )}
        </div>

        <div className="card space-y-3">
          <div className="flex items-center justify-between">
            <h2 className="font-semibold flex items-center gap-2"><CheckCircle2 className="w-4 h-4 text-emerald-400" /> Coach Verification History</h2>
            <Link to="/athlete/change-lab" className="text-xs text-cyan-400 hover:underline flex items-center gap-1">
              <FlaskConical className="w-3.5 h-3.5" /> Change Lab →
            </Link>
          </div>
          {verifications.length === 0 ? (
            <p className="text-sm text-slate-400">No coach verifications recorded yet.</p>
          ) : (
            <div className="space-y-2">
              {verifications.slice(0, 4).map((v) => (
                <div key={v.verificationId} className="p-2.5 bg-slate-950 border border-slate-800 rounded-lg text-xs">
                  <div className="flex justify-between">
                    <span className="font-semibold text-emerald-400">{v.decision}</span>
                    <span className="text-slate-400">Session #{v.analysisId}</span>
                  </div>
                  <div className="text-slate-300 mt-1">{v.explanation}</div>
                </div>
              ))}
            </div>
          )}
        </div>
      </div>
    </div>
  )
}
