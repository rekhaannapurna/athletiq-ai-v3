import React, { useEffect, useState } from 'react'
import { CheckCircle2, ClipboardCheck, Dna, FlaskConical, Users } from 'lucide-react'
import api from '../../api/client'
import MovementDnaPage from '../athlete/MovementDnaPage'
import TechniqueChangeLabPage from '../athlete/TechniqueChangeLabPage'
import GrowthTimelinePage from '../athlete/GrowthTimelinePage'
import RecoveryGuidancePage from '../athlete/RecoveryGuidancePage'
import ReportsPage from '../athlete/ReportsPage'
import VideoReplayPlayer from '../../components/VideoReplayPlayer'
import ConfidenceSkeletonSVG from '../../components/ConfidenceSkeletonSVG'

export default function CoachWorkspace({ section }: { section: string }) {
  const [athletes, setAthletes] = useState<any[]>([])
  const [selectedAthleteId, setSelectedAthleteId] = useState<number | undefined>(undefined)
  const [analyses, setAnalyses] = useState<any[]>([])
  const [selectedAnalysisId, setSelectedAnalysisId] = useState<number | undefined>(undefined)
  const [detail, setDetail] = useState<any>(null)
  const [replay, setReplay] = useState<any>(null)
  const [verifications, setVerifications] = useState<any[]>([])
  const [feedbackHistory, setFeedbackHistory] = useState<any[]>([])
  const [feedbackText, setFeedbackText] = useState('')
  const [verifyForm, setVerifyForm] = useState({ recommendationId: '', decision: 'CONFIRMED', explanation: '' })
  const [msg, setMsg] = useState('')

  useEffect(() => {
    api.get('/coach/athletes').then((r) => {
      setAthletes(r.data)
      if (r.data.length > 0) setSelectedAthleteId(r.data[0].athleteId)
    }).catch(() => {})
    api.get('/coach/feedback').then((r) => setFeedbackHistory(r.data)).catch(() => {})
  }, [])

  useEffect(() => {
    if (!selectedAthleteId) return
    api.get(`/analysis/history?athleteId=${selectedAthleteId}`).then((r) => {
      setAnalyses(r.data)
      const firstDone = r.data.find((a: any) => a.status === 'COMPLETED')
      if (firstDone) setSelectedAnalysisId(firstDone.analysisId)
      else setSelectedAnalysisId(undefined)
    }).catch(() => {})
    api.get(`/coach/verifications?athleteId=${selectedAthleteId}`).then((r) => setVerifications(r.data)).catch(() => {})
  }, [selectedAthleteId])

  useEffect(() => {
    if (!selectedAnalysisId) {
      setDetail(null)
      setReplay(null)
      return
    }
    api.get(`/analysis/${selectedAnalysisId}/results`).then((r) => setDetail(r.data)).catch(() => {})
    api.get(`/analysis/${selectedAnalysisId}/replay`).then((r) => setReplay(r.data)).catch(() => {})
  }, [selectedAnalysisId])

  const submitFeedback = async (e: React.FormEvent) => {
    e.preventDefault()
    if (!selectedAnalysisId || !feedbackText.trim()) return
    await api.post('/coach/feedback', { analysisId: selectedAnalysisId, feedbackText })
    setFeedbackText('')
    setMsg('Feedback saved for athlete.')
    api.get('/coach/feedback').then((r) => setFeedbackHistory(r.data))
  }

  const submitVerification = async (e: React.FormEvent) => {
    e.preventDefault()
    if (!selectedAnalysisId || !verifyForm.explanation.trim()) return
    await api.post('/coach/verifications', {
      analysisId: selectedAnalysisId,
      recommendationId: verifyForm.recommendationId ? Number(verifyForm.recommendationId) : null,
      decision: verifyForm.decision,
      explanation: verifyForm.explanation,
    })
    setVerifyForm({ recommendationId: '', decision: 'CONFIRMED', explanation: '' })
    setMsg('Verification decision recorded separately from AI predictions.')
    if (selectedAthleteId) {
      api.get(`/coach/verifications?athleteId=${selectedAthleteId}`).then((r) => setVerifications(r.data))
    }
  }

  const athleteSelector = (
    <div className="card flex flex-wrap items-center justify-between gap-3">
      <div className="flex items-center gap-2 text-sm font-semibold">
        <Users className="w-4 h-4 text-cyan-400" />
        <span>Assigned Athlete:</span>
      </div>
      <select
        value={selectedAthleteId || ''}
        onChange={(e) => setSelectedAthleteId(Number(e.target.value))}
        className="input-field max-w-xs"
      >
        {athletes.length === 0 && <option value="">No assigned athletes</option>}
        {athletes.map((a) => (
          <option key={a.athleteId} value={a.athleteId}>
            {a.fullName} ({a.completedAnalyses} completed)
          </option>
        ))}
      </select>
    </div>
  )

  if (section === 'movement-dna') {
    return <div className="space-y-5">{athleteSelector}{selectedAthleteId && <MovementDnaPage athleteId={selectedAthleteId} />}</div>
  }
  if (section === 'experiments') {
    return <div className="space-y-5">{athleteSelector}{selectedAthleteId && <TechniqueChangeLabPage athleteId={selectedAthleteId} />}</div>
  }
  if (section === 'reports') {
    return <div className="space-y-5">{athleteSelector}{selectedAthleteId && <ReportsPage athleteId={selectedAthleteId} />}</div>
  }
  if (section === 'recovery') {
    return <div className="space-y-5">{athleteSelector}{selectedAthleteId && <RecoveryGuidancePage athleteId={selectedAthleteId} />}</div>
  }

  return (
    <div className="space-y-6">
      <div>
        <h1 className="text-2xl font-bold capitalize">Coach {section.replace('-', ' ')}</h1>
        <p className="text-sm text-slate-400">Strict coach-athlete assignment permissions enforced on all athlete records.</p>
      </div>

      {athleteSelector}
      {msg && <div className="p-3 rounded bg-emerald-500/15 border border-emerald-500/30 text-emerald-300 text-xs">{msg}</div>}

      {(section === 'overview' || section === 'athletes') && (
        <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
          {athletes.map((a) => (
            <button
              type="button"
              key={a.athleteId}
              onClick={() => setSelectedAthleteId(a.athleteId)}
              className={`card text-left space-y-2 transition ${
                selectedAthleteId === a.athleteId ? 'border-cyan-400 bg-cyan-500/10' : 'hover:border-slate-700'
              }`}
            >
              <div className="font-bold text-base">{a.fullName}</div>
              <div className="text-xs text-slate-400">{a.email} • {a.preferredSport} • {a.dominantHand}-handed</div>
              <div className="text-xs text-cyan-300">Completed Analyses: {a.completedAnalyses}</div>
            </button>
          ))}
          {selectedAthleteId && (
            <div className="md:col-span-2">
              <GrowthTimelinePage athleteId={selectedAthleteId} />
            </div>
          )}
        </div>
      )}

      {(section === 'analysis' || section === 'verification' || section === 'overview') && (
        <div className="card space-y-4">
          <div className="flex flex-wrap items-center justify-between gap-3">
            <h2 className="font-semibold flex items-center gap-2"><CheckCircle2 className="w-4 h-4 text-emerald-400" /> Session Review & AI Verification Layer</h2>
            <select
              value={selectedAnalysisId || ''}
              onChange={(e) => setSelectedAnalysisId(Number(e.target.value))}
              className="input-field max-w-xs"
            >
              {analyses.filter((a) => a.status === 'COMPLETED').map((a) => (
                <option key={a.analysisId} value={a.analysisId}>Session #{a.analysisId} — {a.fileName}</option>
              ))}
            </select>
          </div>

          {detail && (
            <div className="space-y-4">
              {replay && (
                <VideoReplayPlayer
                  videoId={replay.videoId}
                  hasAnnotatedVideo={replay.hasAnnotatedVideo}
                  fps={replay.fps}
                  frames={replay.frames || []}
                  events={replay.movementEvents || []}
                />
              )}

              {detail.confidenceMap && (
                <ConfidenceSkeletonSVG landmarks={detail.confidenceMap} metrics={detail.metrics || []} />
              )}

              <div className="grid grid-cols-1 lg:grid-cols-2 gap-4">
                <div className="bg-slate-950 border border-slate-800 rounded-xl p-4 space-y-2">
                  <div className="text-xs font-semibold text-cyan-400 uppercase">AI-Generated Observations</div>
                  {(detail.observations || []).map((o: any) => (
                    <div key={o.recommendationId} className="p-2.5 bg-slate-900 rounded text-xs space-y-1">
                      <div className="font-semibold">#{o.recommendationId} [{o.category}] {o.metricName}</div>
                      <div className="text-slate-300">{o.observedResult}</div>
                    </div>
                  ))}
                </div>

                <form onSubmit={submitVerification} className="bg-slate-950 border border-slate-800 rounded-xl p-4 space-y-3">
                  <div className="text-xs font-semibold text-emerald-400 uppercase">Submit Coach Verification Decision</div>
                  <select
                    value={verifyForm.recommendationId}
                    onChange={(e) => setVerifyForm({ ...verifyForm, recommendationId: e.target.value })}
                    className="input-field text-xs"
                  >
                    <option value="">General Session Verification</option>
                    {(detail.observations || []).map((o: any) => (
                      <option key={o.recommendationId} value={o.recommendationId}>
                        Observation #{o.recommendationId}: {o.metricName}
                      </option>
                    ))}
                  </select>
                  <select
                    value={verifyForm.decision}
                    onChange={(e) => setVerifyForm({ ...verifyForm, decision: e.target.value })}
                    className="input-field text-xs"
                  >
                    <option value="CONFIRMED">Confirmed</option>
                    <option value="NEEDS_CORRECTION">Needs Correction</option>
                    <option value="NOT_APPLICABLE">Not Applicable</option>
                    <option value="ADDITIONAL_OBSERVATION">Additional Observation</option>
                  </select>
                  <textarea
                    required
                    rows={3}
                    value={verifyForm.explanation}
                    onChange={(e) => setVerifyForm({ ...verifyForm, explanation: e.target.value })}
                    placeholder="Coach explanation comparing your judgement against the AI observation..."
                    className="input-field text-xs"
                  />
                  <button type="submit" className="btn-primary text-xs">Save Verification</button>
                </form>
              </div>
            </div>
          )}

          {verifications.length > 0 && (
            <div className="space-y-2 pt-2 border-t border-slate-800">
              <div className="text-xs font-semibold text-slate-300">Coach vs AI Verification Log</div>
              {verifications.map((v) => (
                <div key={v.verificationId} className="bg-slate-950 border border-slate-800 rounded-lg p-3 text-xs space-y-1">
                  <div className="flex justify-between">
                    <span className="font-semibold text-emerald-400">{v.decision}</span>
                    <span className="text-slate-500">Session #{v.analysisId} • {new Date(v.verifiedAt).toLocaleString()}</span>
                  </div>
                  <div className="text-slate-400">AI Observation: {v.aiObservation}</div>
                  <div className="text-slate-200">Coach Explanation: {v.explanation}</div>
                </div>
              ))}
            </div>
          )}
        </div>
      )}

      {(section === 'feedback' || section === 'overview') && (
        <div className="card space-y-3">
          <h2 className="font-semibold flex items-center gap-2"><ClipboardCheck className="w-4 h-4 text-cyan-400" /> Contextual Coach Feedback</h2>
          <form onSubmit={submitFeedback} className="flex gap-2">
            <input
              value={feedbackText}
              onChange={(e) => setFeedbackText(e.target.value)}
              placeholder="Write coaching feedback for the selected session..."
              className="input-field"
            />
            <button type="submit" disabled={!selectedAnalysisId} className="btn-primary">Send Feedback</button>
          </form>
          <div className="space-y-2">
            {feedbackHistory.map((f) => (
              <div key={f.feedbackId} className="bg-slate-950 p-2.5 rounded border border-slate-800 text-xs">
                <span className="font-semibold text-cyan-300">{f.athleteName} (Session #{f.analysisId}): </span>
                <span>{f.feedbackText}</span>
              </div>
            ))}
          </div>
        </div>
      )}
    </div>
  )
}
