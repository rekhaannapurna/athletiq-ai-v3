import React, { useEffect, useState } from 'react'
import { Link } from 'react-router-dom'
import { Activity, ExternalLink } from 'lucide-react'
import api from '../../api/client'

export default function GrowthTimelinePage({ athleteId }: { athleteId?: number }) {
  const [events, setEvents] = useState<any[]>([])

  useEffect(() => {
    const q = athleteId ? `?athleteId=${athleteId}` : ''
    api.get(`/timeline${q}`).then((r) => setEvents(r.data)).catch(() => {})
  }, [athleteId])

  return (
    <div className="space-y-6 max-w-4xl">
      <div>
        <h1 className="text-2xl font-bold flex items-center gap-2">
          <Activity className="w-6 h-6 text-cyan-400" /> Athlete Growth Timeline
        </h1>
        <p className="text-sm text-slate-400">
          Chronological record of analyses, practice experiments, completed drills, coach verifications, and milestones.
        </p>
      </div>

      {events.length === 0 ? (
        <div className="card text-sm text-slate-400">No timeline milestones recorded yet.</div>
      ) : (
        <div className="relative border-l border-slate-800 ml-3 pl-6 space-y-4">
          {events.map((ev) => (
            <div key={ev.milestoneId} className="card relative">
              <span className="w-3 h-3 rounded-full bg-cyan-400 absolute -left-[31px] top-6 ring-4 ring-slate-950" />
              <div className="flex flex-wrap items-center justify-between gap-2">
                <span className="text-[11px] font-semibold uppercase tracking-wide text-cyan-300">{ev.eventType.replace(/_/g, ' ')}</span>
                <span className="text-xs text-slate-500">{new Date(ev.occurredAt).toLocaleString()}</span>
              </div>
              <h3 className="font-semibold text-base mt-1">{ev.title}</h3>
              <p className="text-xs text-slate-300 mt-1">{ev.description}</p>
              {ev.relatedAnalysisId && !athleteId && (
                <Link to={`/athlete/analysis/${ev.relatedAnalysisId}`} className="inline-flex items-center gap-1 text-xs text-cyan-400 hover:underline mt-2">
                  <span>Open Analysis Report #{ev.relatedAnalysisId}</span>
                  <ExternalLink className="w-3 h-3" />
                </Link>
              )}
            </div>
          ))}
        </div>
      )}
    </div>
  )
}
