import React, { useEffect, useState } from 'react'
import { useSearchParams } from 'react-router-dom'
import { CheckCircle2, FlaskConical, PlayCircle } from 'lucide-react'
import api, { getVideoStreamUrl } from '../../api/client'

export default function TechniqueChangeLabPage({ athleteId }: { athleteId?: number }) {
  const [searchParams] = useSearchParams()
  const [experiments, setExperiments] = useState<any[]>([])
  const [focusAreas, setFocusAreas] = useState<any[]>([])
  const [analyses, setAnalyses] = useState<any[]>([])
  const [baselineId, setBaselineId] = useState(searchParams.get('baselineId') || '')
  const [focusKey, setFocusKey] = useState('knee_angle_variation')
  const [title, setTitle] = useState('')
  const [followupMap, setFollowupMap] = useState<Record<number, string>>({})
  const [drillNotes, setDrillNotes] = useState<Record<string, string>>({})
  const [error, setError] = useState('')

  const load = () => {
    const q = athleteId ? `?athleteId=${athleteId}` : ''
    api.get(`/change-lab/experiments${q}`).then((r) => setExperiments(r.data)).catch(() => {})
    api.get('/change-lab/focus-areas').then((r) => setFocusAreas(r.data)).catch(() => {})
    api.get(`/analysis/history${q}`).then((r) => {
      const completed = (r.data || []).filter((a: any) => a.status === 'COMPLETED')
      setAnalyses(completed)
      if (completed.length > 0 && !baselineId) setBaselineId(String(completed[0].analysisId))
    }).catch(() => {})
  }

  useEffect(() => { load() }, [athleteId])

  const createExp = async (e: React.FormEvent) => {
    e.preventDefault()
    setError('')
    try {
      await api.post('/change-lab/experiments', {
        baselineAnalysisId: Number(baselineId),
        focusAreaKey: focusKey,
        title: title || undefined,
        targetDurationDays: 14,
      })
      setTitle('')
      load()
    } catch (err: any) {
      setError(err.response?.data?.error || 'Could not create experiment.')
    }
  }

  const evaluateFollowup = async (expId: number) => {
    setError('')
    const fId = followupMap[expId]
    if (!fId) return setError('Select a follow-up completed analysis first.')
    try {
      await api.post(`/change-lab/experiments/${expId}/evaluate`, { followupAnalysisId: Number(fId) })
      load()
    } catch (err: any) {
      setError(err.response?.data?.error || 'Could not evaluate follow-up.')
    }
  }

  const logExpDrill = async (expId: number, drill: any) => {
    setError('')
    const key = `${expId}-${drill.drillId}`
    try {
      await api.post('/practice/log', {
        drillId: drill.drillId,
        experimentId: expId,
        completedSets: drill.sets,
        completedReps: drill.repetitions,
        durationMinutes: drill.durationMinutes,
        notes: drillNotes[key] || 'Logged from Change Lab',
      })
      setDrillNotes({ ...drillNotes, [key]: '' })
      load()
    } catch (err: any) {
      setError(err.response?.data?.error || 'Could not log drill.')
    }
  }

  return (
    <div className="space-y-6">
      <div>
        <h1 className="text-2xl font-bold flex items-center gap-2">
          <FlaskConical className="w-6 h-6 text-cyan-400" /> AI Technique Change Lab
        </h1>
        <p className="text-sm text-slate-400">
          Test whether a structured practice intervention produces measurable movement changes between comparable recordings.
        </p>
      </div>

      {error && <div className="p-3 rounded-lg bg-rose-500/15 border border-rose-500/30 text-rose-300 text-sm">{error}</div>}

      {/* Create Practice Experiment (Steps 1–3) */}
      {!athleteId && (
        <form onSubmit={createExp} className="card space-y-4">
          <h2 className="font-semibold text-base">Start New Practice Experiment (Steps 1–3)</h2>
          <div className="grid grid-cols-1 md:grid-cols-3 gap-4">
            <div>
              <label className="block text-xs text-slate-300 mb-1">1. Baseline Completed Analysis</label>
              <select value={baselineId} onChange={(e) => setBaselineId(e.target.value)} className="input-field" required>
                <option value="">Select baseline...</option>
                {analyses.map((a) => (
                  <option key={a.analysisId} value={a.analysisId}>Session #{a.analysisId} ({a.fileName})</option>
                ))}
              </select>
            </div>
            <div>
              <label className="block text-xs text-slate-300 mb-1">2. Focus Area</label>
              <select value={focusKey} onChange={(e) => setFocusKey(e.target.value)} className="input-field">
                {focusAreas.map((f) => (
                  <option key={f.focusAreaKey} value={f.focusAreaKey}>{f.title}</option>
                ))}
              </select>
            </div>
            <div>
              <label className="block text-xs text-slate-300 mb-1">3. Experiment Title (optional)</label>
              <input value={title} onChange={(e) => setTitle(e.target.value)} placeholder="e.g. 2-Week Front Knee Trial" className="input-field" />
            </div>
          </div>
          <button type="submit" disabled={!baselineId} className="btn-primary">Create Structured Experiment</button>
        </form>
      )}

      {/* Active & Evaluated Experiments (Steps 4–7) */}
      <div className="space-y-4">
        {experiments.length === 0 ? (
          <div className="card text-sm text-slate-400">No experiments started yet. Complete a video analysis first.</div>
        ) : (
          experiments.map((exp) => (
            <div key={exp.experimentId} className="card space-y-4">
              <div className="flex flex-wrap items-center justify-between gap-2">
                <div>
                  <h3 className="font-bold text-lg">{exp.title}</h3>
                  <div className="text-xs text-slate-400">
                    Focus: <span className="text-cyan-300">{exp.focusAreaTitle}</span> | Target Metric:{' '}
                    <span className="font-mono">{exp.targetMeasurement}</span> | Baseline Session #{exp.baselineAnalysisId}
                  </div>
                </div>
                <span className={`px-3 py-1 rounded-full text-xs font-semibold ${
                  exp.status === 'EVALUATED' ? 'bg-emerald-500/20 text-emerald-300' : 'bg-cyan-500/20 text-cyan-300'
                }`}>
                  {exp.status}
                </span>
              </div>

              <div className="grid grid-cols-1 md:grid-cols-2 gap-3 text-xs bg-slate-950 p-3 rounded-lg border border-slate-800">
                <div><span className="text-slate-400 font-semibold">Objective: </span>{exp.practiceObjective}</div>
                <div><span className="text-slate-400 font-semibold">Completion Criteria: </span>{exp.completionCriteria}</div>
              </div>

              {/* Recommended Drills & Step 4 Practice Tracking */}
              <div>
                <div className="text-xs font-semibold text-slate-300 mb-2">Verified Practice Drills ({exp.drills?.length || 0})</div>
                <div className="grid grid-cols-1 md:grid-cols-2 gap-2.5">
                  {(exp.drills || []).map((d: any) => {
                    const nKey = `${exp.experimentId}-${d.drillId}`
                    return (
                      <div key={d.drillId} className="bg-slate-950 border border-slate-800 rounded-lg p-3 text-xs space-y-2">
                        <div>
                          <div className="font-semibold text-cyan-300">{d.name}</div>
                          <div className="text-slate-400 mt-0.5">{d.sets} sets × {d.repetitions} reps • {d.durationMinutes} min</div>
                        </div>
                        {!athleteId && !exp.result && (
                          <div className="flex gap-2">
                            <input
                              value={drillNotes[nKey] || ''}
                              onChange={(e) => setDrillNotes({ ...drillNotes, [nKey]: e.target.value })}
                              placeholder="Practice note..."
                              className="input-field text-xs py-1"
                            />
                            <button type="button" onClick={() => logExpDrill(exp.experimentId, d)} className="btn-secondary text-xs py-1 px-2.5 shrink-0">
                              Log Done
                            </button>
                          </div>
                        )}
                      </div>
                    )
                  })}
                </div>
                {(exp.drillProgress || []).length > 0 && (
                  <div className="mt-2 space-y-1">
                    <div className="text-[11px] font-semibold text-slate-400">Logged Practice Sessions ({exp.drillProgress.length})</div>
                    {exp.drillProgress.slice(0, 4).map((dp: any) => (
                      <div key={dp.progressId} className="text-[11px] text-slate-300 bg-slate-950/60 px-2.5 py-1 rounded flex justify-between">
                        <span>{dp.drillName} ({dp.completedSets}×{dp.completedReps}) — {dp.notes}</span>
                        <span className="text-slate-500">{dp.practiceDate}</span>
                      </div>
                    ))}
                  </div>
                )}
              </div>

              {/* Step 5: Link Follow-Up Video */}
              {!exp.result && !athleteId && (
                <div className="flex flex-wrap items-center gap-3 pt-2 border-t border-slate-800">
                  <select
                    value={followupMap[exp.experimentId] || ''}
                    onChange={(e) => setFollowupMap({ ...followupMap, [exp.experimentId]: e.target.value })}
                    className="input-field max-w-sm"
                  >
                    <option value="">Select Follow-Up Completed Analysis...</option>
                    {analyses
                      .filter((a) => a.analysisId !== exp.baselineAnalysisId)
                      .map((a) => (
                        <option key={a.analysisId} value={a.analysisId}>Session #{a.analysisId} ({a.fileName})</option>
                      ))}
                  </select>
                  <button onClick={() => evaluateFollowup(exp.experimentId)} className="btn-primary text-xs">
                    <PlayCircle className="w-4 h-4" /> Compare & Evaluate Experiment
                  </button>
                </div>
              )}

              {/* Steps 6–7: Measurement Comparison & Outcome */}
              {exp.result && (
                <div className="bg-slate-950 border border-slate-700 rounded-xl p-4 space-y-3">
                  <div className="flex flex-wrap items-center justify-between gap-2">
                    <div className="flex items-center gap-2 font-bold text-sm">
                      <CheckCircle2 className="w-4 h-4 text-emerald-400" />
                      <span>Outcome: {exp.result.outcome.replace(/_/g, ' ')}</span>
                    </div>
                    <span className="text-xs text-slate-400">
                      Comparable: {exp.result.isComparable ? 'Yes' : 'No'}
                    </span>
                  </div>
                  <p className="text-xs text-slate-200">{exp.result.summary}</p>
                  <div className="grid grid-cols-2 sm:grid-cols-4 gap-3 text-xs">
                    <div className="bg-slate-900 p-2.5 rounded">
                      <div className="text-slate-400">Baseline</div>
                      <div className="font-mono font-bold">{exp.result.baselineValue ?? 'N/A'}</div>
                      <div className="text-[11px] text-slate-500">Conf: {exp.result.baselineConfidence != null ? `${Math.round(exp.result.baselineConfidence * 100)}%` : 'N/A'}</div>
                    </div>
                    <div className="bg-slate-900 p-2.5 rounded">
                      <div className="text-slate-400">Follow-up</div>
                      <div className="font-mono font-bold">{exp.result.followupValue ?? 'N/A'}</div>
                      <div className="text-[11px] text-slate-500">Conf: {exp.result.followupConfidence != null ? `${Math.round(exp.result.followupConfidence * 100)}%` : 'N/A'}</div>
                    </div>
                    <div className="bg-slate-900 p-2.5 rounded">
                      <div className="text-slate-400">Absolute Delta</div>
                      <div className="font-mono font-bold text-cyan-300">{exp.result.absoluteDifference ?? 'N/A'}</div>
                    </div>
                    <div className="bg-slate-900 p-2.5 rounded">
                      <div className="text-slate-400">% Difference</div>
                      <div className="font-mono font-bold text-cyan-300">
                        {exp.result.percentageDifference != null ? `${exp.result.percentageDifference}%` : 'N/A'}
                      </div>
                    </div>
                  </div>

                  {/* Before & After Side-by-Side Video Comparison */}
                  {exp.baselineVideoId && exp.followupVideoId && (
                    <div className="grid grid-cols-1 md:grid-cols-2 gap-3 pt-2">
                      <div>
                        <div className="text-xs text-slate-400 mb-1">Before (Baseline #{exp.baselineAnalysisId})</div>
                        <video controls className="w-full rounded bg-black aspect-video" src={getVideoStreamUrl(exp.baselineVideoId, false)} />
                      </div>
                      <div>
                        <div className="text-xs text-slate-400 mb-1">After (Follow-up #{exp.followupAnalysisId})</div>
                        <video controls className="w-full rounded bg-black aspect-video" src={getVideoStreamUrl(exp.followupVideoId, false)} />
                      </div>
                    </div>
                  )}
                </div>
              )}
            </div>
          ))
        )}
      </div>
    </div>
  )
}
