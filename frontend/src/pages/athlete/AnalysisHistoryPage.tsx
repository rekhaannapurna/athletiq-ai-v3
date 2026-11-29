import React, { useEffect, useState } from 'react'
import { Link } from 'react-router-dom'
import { Download, Eye, GitCompare, Trash2 } from 'lucide-react'
import api from '../../api/client'

export default function AnalysisHistoryPage() {
  const [history, setHistory] = useState<any[]>([])
  const [baseId, setBaseId] = useState<string>('')
  const [currId, setCurrId] = useState<string>('')
  const [compareResult, setCompareResult] = useState<any>(null)

  const load = () => {
    api.get('/analysis/history').then((r) => setHistory(r.data)).catch(() => {})
  }

  useEffect(() => { load() }, [])

  const completed = history.filter((h) => h.status === 'COMPLETED')

  const compare = async () => {
    if (!baseId || !currId) return
    const { data } = await api.get(`/progress/compare?baselineAnalysisId=${baseId}&currentAnalysisId=${currId}`)
    setCompareResult(data)
  }

  const deleteVideo = async (videoId: number) => {
    if (!confirm('Delete this video and all associated analysis records?')) return
    await api.delete(`/videos/${videoId}`)
    load()
  }

  const downloadPdf = async (analysisId: number) => {
    const res = await api.get(`/reports/${analysisId}/download`, { responseType: 'blob' })
    const url = window.URL.createObjectURL(new Blob([res.data]))
    const a = document.createElement('a')
    a.href = url
    a.download = `athletiq_report_${analysisId}.pdf`
    a.click()
  }

  return (
    <div className="space-y-6">
      <div>
        <h1 className="text-2xl font-bold">Analysis History & Session Comparison</h1>
        <p className="text-sm text-slate-400">Revisit completed sessions, download PDF reports, or compare two sessions directly.</p>
      </div>

      {/* Session Comparison */}
      <div className="card space-y-3">
        <h2 className="font-semibold flex items-center gap-2 text-sm">
          <GitCompare className="w-4 h-4 text-cyan-400" /> Compare Two Completed Sessions
        </h2>
        <div className="flex flex-wrap gap-3 items-center">
          <select value={baseId} onChange={(e) => setBaseId(e.target.value)} className="input-field max-w-xs">
            <option value="">Select Previous Session</option>
            {completed.map((c) => (
              <option key={c.analysisId} value={c.analysisId}>Session #{c.analysisId} — {c.fileName}</option>
            ))}
          </select>
          <select value={currId} onChange={(e) => setCurrId(e.target.value)} className="input-field max-w-xs">
            <option value="">Select Current Session</option>
            {completed.map((c) => (
              <option key={c.analysisId} value={c.analysisId}>Session #{c.analysisId} — {c.fileName}</option>
            ))}
          </select>
          <button onClick={compare} disabled={!baseId || !currId} className="btn-primary">Compare</button>
        </div>

        {compareResult && (
          <div className="overflow-x-auto pt-2">
            <p className="text-xs text-amber-300 mb-2">{compareResult.note}</p>
            <table className="w-full text-xs text-left border-collapse">
              <thead>
                <tr className="border-b border-slate-800 text-slate-400">
                  <th className="py-2">Metric</th>
                  <th>Previous</th>
                  <th>Current</th>
                  <th>Difference</th>
                </tr>
              </thead>
              <tbody>
                {compareResult.comparisons.map((c: any) => (
                  <tr key={c.metricName} className="border-b border-slate-800/60">
                    <td className="py-2 font-medium">{c.metricLabel}</td>
                    <td className="font-mono">{String(c.previousValue)} {c.unit}</td>
                    <td className="font-mono">{String(c.currentValue)} {c.unit}</td>
                    <td className="font-mono text-cyan-300">{String(c.difference)}</td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
      </div>

      {/* History List */}
      <div className="space-y-3">
        {history.length === 0 ? (
          <div className="card text-sm text-slate-400">No video analyses yet. Start from New Analysis.</div>
        ) : (
          history.map((item) => (
            <div key={item.analysisId} className="card flex flex-wrap items-center justify-between gap-4">
              <div>
                <div className="flex items-center gap-2">
                  <span className="font-semibold">Session #{item.analysisId}</span>
                  <span className="text-xs text-slate-400">({item.fileName})</span>
                  <span className={`text-[11px] px-2 py-0.5 rounded-full font-semibold ${
                    item.status === 'COMPLETED' ? 'bg-emerald-500/20 text-emerald-300' :
                    item.status === 'FAILED' ? 'bg-rose-500/20 text-rose-300' : 'bg-cyan-500/20 text-cyan-300'
                  }`}>
                    {item.status}
                  </span>
                </div>
                <p className="text-xs text-slate-400 mt-1">{item.summary || item.errorMessage || 'Processing...'}</p>
              </div>
              <div className="flex items-center gap-2">
                {item.status === 'COMPLETED' && (
                  <>
                    <Link to={`/athlete/analysis/${item.analysisId}`} className="btn-primary text-xs">
                      <Eye className="w-3.5 h-3.5" /> Replay & Details
                    </Link>
                    <button onClick={() => downloadPdf(item.analysisId)} className="btn-secondary text-xs">
                      <Download className="w-3.5 h-3.5" /> PDF
                    </button>
                  </>
                )}
                <button onClick={() => deleteVideo(item.videoId)} className="btn-secondary text-xs text-rose-300">
                  <Trash2 className="w-3.5 h-3.5" />
                </button>
              </div>
            </div>
          ))
        )}
      </div>
    </div>
  )
}
