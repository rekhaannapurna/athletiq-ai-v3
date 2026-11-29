import React, { useEffect, useState } from 'react'
import { Download, FileText } from 'lucide-react'
import api from '../../api/client'

export default function ReportsPage({ athleteId }: { athleteId?: number }) {
  const [analyses, setAnalyses] = useState<any[]>([])

  useEffect(() => {
    const q = athleteId ? `?athleteId=${athleteId}` : ''
    api.get(`/analysis/history${q}`).then((r) => {
      setAnalyses((r.data || []).filter((a: any) => a.status === 'COMPLETED'))
    }).catch(() => {})
  }, [athleteId])

  const downloadPdf = async (analysisId: number) => {
    const res = await api.get(`/reports/${analysisId}/download`, { responseType: 'blob' })
    const url = window.URL.createObjectURL(new Blob([res.data]))
    const a = document.createElement('a')
    a.href = url
    a.download = `athletiq_report_${analysisId}.pdf`
    a.click()
  }

  return (
    <div className="space-y-5">
      <div>
        <h1 className="text-2xl font-bold flex items-center gap-2"><FileText className="w-6 h-6 text-cyan-400" /> Performance PDF Reports</h1>
        <p className="text-sm text-slate-400">Downloadable PDF summaries with measurements, observations, coach verification, and AI limitations.</p>
      </div>
      <div className="space-y-3">
        {analyses.length === 0 ? (
          <div className="card text-sm text-slate-400">No completed analysis reports available yet.</div>
        ) : (
          analyses.map((a) => (
            <div key={a.analysisId} className="card flex items-center justify-between gap-4">
              <div>
                <div className="font-semibold">Session #{a.analysisId} — {a.activity}</div>
                <div className="text-xs text-slate-400">{a.fileName} • {a.summary}</div>
              </div>
              <button onClick={() => downloadPdf(a.analysisId)} className="btn-primary text-xs shrink-0">
                <Download className="w-4 h-4" /> Download PDF
              </button>
            </div>
          ))
        )}
      </div>
    </div>
  )
}
