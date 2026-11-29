import React, { useEffect, useState } from 'react'
import { CalendarCheck, CheckSquare } from 'lucide-react'
import api from '../../api/client'

export default function PracticePlannerPage() {
  const [planner, setPlanner] = useState<any>(null)
  const [notes, setNotes] = useState<Record<number, string>>({})

  const load = () => {
    api.get('/practice/planner').then((r) => setPlanner(r.data)).catch(() => {})
  }
  useEffect(() => { load() }, [])

  const completeDrill = async (drill: any) => {
    await api.post('/practice/log', {
      drillId: drill.drillId,
      completedSets: drill.sets,
      completedReps: drill.repetitions,
      durationMinutes: drill.durationMinutes,
      notes: notes[drill.drillId] || 'Completed daily drill checklist.',
    })
    setNotes({ ...notes, [drill.drillId]: '' })
    load()
  }

  if (!planner) return <div className="card text-sm text-slate-400">Loading practice planner...</div>

  return (
    <div className="space-y-6">
      <div>
        <h1 className="text-2xl font-bold flex items-center gap-2">
          <CalendarCheck className="w-6 h-6 text-cyan-400" /> Practice Planner & Drill Tracker
        </h1>
        <p className="text-sm text-slate-400">
          Daily verified practice checklist mapped directly to your monitored movement metrics ({planner.todayDate}).
        </p>
      </div>

      {/* Daily Practice Checklist */}
      <div className="card space-y-3">
        <h2 className="font-semibold">Today's Verified Drill Checklist</h2>
        <div className="grid grid-cols-1 md:grid-cols-2 gap-3">
          {(planner.recommendedDrills || []).map((d: any) => (
            <div key={d.drillId} className="bg-slate-950 border border-slate-800 rounded-xl p-4 space-y-2">
              <div className="flex justify-between items-start gap-2">
                <div className="font-semibold text-sm text-cyan-300">{d.name}</div>
                <span className="text-[11px] bg-slate-800 px-2 py-0.5 rounded">{d.linkedMetricName}</span>
              </div>
              <p className="text-xs text-slate-300">{d.description}</p>
              <div className="text-xs text-slate-400">
                Target: {d.sets} sets × {d.repetitions} reps • {d.durationMinutes} min
              </div>
              <div className="text-[11px] text-emerald-300">Criteria: {d.completionCriteria}</div>
              <div className="flex gap-2 pt-1">
                <input
                  value={notes[d.drillId] || ''}
                  onChange={(e) => setNotes({ ...notes, [d.drillId]: e.target.value })}
                  placeholder="Practice notes..."
                  className="input-field text-xs"
                />
                <button onClick={() => completeDrill(d)} className="btn-primary text-xs shrink-0">
                  <CheckSquare className="w-3.5 h-3.5" /> Log Done
                </button>
              </div>
            </div>
          ))}
        </div>
      </div>

      {/* Practice Calendar & History */}
      <div className="grid grid-cols-1 lg:grid-cols-2 gap-6">
        <div className="card space-y-3">
          <h3 className="font-semibold">Practice Calendar Summary</h3>
          {(planner.calendar || []).length === 0 ? (
            <p className="text-xs text-slate-400">No practice days logged yet.</p>
          ) : (
            <div className="space-y-2">
              {planner.calendar.map((day: any) => (
                <div key={day.date} className="flex justify-between text-xs bg-slate-950 p-2.5 rounded border border-slate-800">
                  <span className="font-mono text-slate-200">{day.date}</span>
                  <span className="text-cyan-300">{day.drillsCompleted} drill(s) • {day.totalMinutes} min</span>
                </div>
              ))}
            </div>
          )}
        </div>

        <div className="card space-y-3">
          <h3 className="font-semibold">Completed Drill History ({planner.totalCompletedDrills})</h3>
          <div className="space-y-2 max-h-64 overflow-y-auto">
            {(planner.history || []).map((h: any) => (
              <div key={h.progressId} className="text-xs bg-slate-950 p-2.5 rounded border border-slate-800">
                <div className="flex justify-between font-semibold">
                  <span>{h.drillName}</span>
                  <span className="text-slate-400">{h.practiceDate}</span>
                </div>
                <div className="text-slate-400 mt-0.5">
                  {h.completedSets} sets × {h.completedReps} reps ({h.durationMinutes} min) — {h.notes}
                </div>
              </div>
            ))}
          </div>
        </div>
      </div>
    </div>
  )
}
