import React, { useEffect, useState } from 'react'
import { Link, useParams } from 'react-router-dom'
import { AlertCircle, Download, FlaskConical, ShieldAlert } from 'lucide-react'
import api from '../../api/client'
import VideoReplayPlayer from '../../components/VideoReplayPlayer'
import ConfidenceSkeletonSVG from '../../components/ConfidenceSkeletonSVG'

export default function AnalysisDetailPage() {
  const { analysisId } = useParams()
  const [result, setResult] = useState<any>(null)
  const [replay, setReplay] = useState<any>(null)
  const [tab, setTab] = useState<'replay' | 'confidence' | 'metrics'>('replay')

  useEffect(() => {
    if (!analysisId) return
    api.get(`/analysis/${analysisId}/results`).then((r) => setResult(r.data)).catch(() => {})
    api.get(`/analysis/${analysisId}/replay`).then((r) => setReplay(r.data)).catch(() => {})
  }, [analysisId])

  const downloadPdf = async () => {
    const res = await api.get(`/reports/${analysisId}/download`, { responseType: 'blob' })
    const url = window.URL.createObjectURL(new Blob([res.data]))
    const a = document.createElement('a')
    a.href = url
    a.download = `athletiq_report_${analysisId}.pdf`
    a.click()
  }

  if (!result) return <div className="card text-sm text-slate-400">Loading analysis results...</div>

  return (
    <div className="space-y-6">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <div>
          <h1 className="text-2xl font-bold">Analysis Session #{result.analysisId}</h1>
          <p className="text-sm text-slate-400">
            {result.sport} — {result.activity} | Orientation: {result.videoMetadata?.orientation} | Angle: {result.videoMetadata?.cameraAngle}
          </p>
        </div>
        <div className="flex flex-wrap gap-2">
          <Link to={`/athlete/change-lab?baselineId=${result.analysisId}`} className="btn-secondary">
            <FlaskConical className="w-4 h-4" /> Send to Change Lab
          </Link>
          <button onClick={downloadPdf} className="btn-primary">
            <Download className="w-4 h-4" /> Download PDF Report
          </button>
        </div>
      </div>

      <div className="card text-sm text-slate-200">{result.summary}</div>

      <div className="flex gap-2 border-b border-slate-800 pb-2">
        <button onClick={() => setTab('replay')} className={tab === 'replay' ? 'btn-primary text-xs' : 'btn-secondary text-xs'}>
          AI Performance Replay
        </button>
        <button onClick={() => setTab('confidence')} className={tab === 'confidence' ? 'btn-primary text-xs' : 'btn-secondary text-xs'}>
          Technique Confidence Map
        </button>
        <button onClick={() => setTab('metrics')} className={tab === 'metrics' ? 'btn-primary text-xs' : 'btn-secondary text-xs'}>
          Measurements & Coach Verification
        </button>
      </div>

      {tab === 'replay' && replay && (
        <div className="card">
          <VideoReplayPlayer
            videoId={replay.videoId}
            hasAnnotatedVideo={replay.hasAnnotatedVideo}
            fps={replay.fps}
            frames={replay.frames || []}
            events={replay.movementEvents || []}
          />
        </div>
      )}

      {tab === 'confidence' && (
        <div className="card">
          <ConfidenceSkeletonSVG landmarks={result.confidenceMap || []} metrics={result.metrics || []} />
        </div>
      )}

      {tab === 'metrics' && (
        <div className="space-y-5">
          <div className="card overflow-x-auto">
            <h3 className="font-semibold mb-3">Raw Movement Measurements (2D Video Proxies)</h3>
            <table className="w-full text-xs text-left">
              <thead>
                <tr className="border-b border-slate-800 text-slate-400">
                  <th className="py-2">Metric</th>
                  <th>Measured Value</th>
                  <th>Confidence</th>
                  <th>Sample Size</th>
                  <th>Formula</th>
                </tr>
              </thead>
              <tbody>
                {(result.metrics || []).map((m: any) => (
                  <tr key={m.metricName} className="border-b border-slate-800/60">
                    <td className="py-2.5 font-medium">{m.metricLabel}</td>
                    <td className="font-mono">
                      {m.isReliable && m.metricValue != null ? `${m.metricValue} ${m.unit}` : 'Unreliable / Excluded'}
                    </td>
                    <td>{m.confidence != null ? `${Math.round(m.confidence * 100)}%` : 'N/A'}</td>
                    <td>{m.sampleSize}</td>
                    <td className="text-slate-400 font-mono text-[11px]">{m.formulaRef}</td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>

          <div className="card space-y-3">
            <h3 className="font-semibold">Rule-Based Observations vs Coach Verification</h3>
            {(result.observations || []).map((o: any) => (
              <div key={o.recommendationId} className="bg-slate-950 border border-slate-800 rounded-lg p-3 text-xs space-y-1">
                <div className="flex justify-between">
                  <span className="font-semibold text-cyan-300">{o.category}</span>
                  <span className="text-slate-400">{o.isConfirmed ? 'Confirmed landmark visibility' : 'Insufficient landmark data'}</span>
                </div>
                <div className="text-slate-200">{o.observedResult}</div>
                <div className="text-slate-400">Rule: {o.ruleReference}</div>
                <div className="text-emerald-300">Guidance: {o.recommendationText}</div>
              </div>
            ))}

            {(result.coachVerifications || []).length > 0 && (
              <div className="pt-2 border-t border-slate-800 space-y-2">
                <div className="text-xs font-semibold text-emerald-400">Coach Verification Decisions</div>
                {result.coachVerifications.map((cv: any) => (
                  <div key={cv.verificationId} className="bg-emerald-950/20 border border-emerald-800/40 rounded-lg p-2.5 text-xs">
                    <div className="font-semibold">{cv.decision} — {cv.coachName}</div>
                    <div className="text-slate-300 mt-0.5">{cv.explanation}</div>
                  </div>
                ))}
              </div>
            )}

            {(result.coachFeedback || []).length > 0 && (
              <div className="pt-2 border-t border-slate-800 space-y-2">
                <div className="text-xs font-semibold text-cyan-400">Contextual Coach Feedback</div>
                {result.coachFeedback.map((fb: any) => (
                  <div key={fb.feedbackId} className="bg-slate-950 border border-slate-800 rounded-lg p-2.5 text-xs">
                    <div className="font-semibold text-slate-200">{fb.coachName}</div>
                    <div className="text-slate-300 mt-0.5">{fb.feedbackText}</div>
                  </div>
                ))}
              </div>
            )}
          </div>
        </div>
      )}

      <div className="card bg-amber-950/20 border-amber-800/40 space-y-1.5">
        <div className="text-xs font-semibold text-amber-300 flex items-center gap-1.5">
          <ShieldAlert className="w-4 h-4" /> Measurement Limitations & Scientific Disclosures
        </div>
        {(result.limitations || []).map((l: string, i: number) => (
          <div key={i} className="text-xs text-slate-300 flex items-start gap-1.5">
            <AlertCircle className="w-3.5 h-3.5 text-amber-400 mt-0.5 shrink-0" />
            <span>{l}</span>
          </div>
        ))}
      </div>
    </div>
  )
}
