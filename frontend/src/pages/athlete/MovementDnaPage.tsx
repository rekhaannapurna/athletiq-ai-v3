import React, { useEffect, useState } from 'react'
import { Line, LineChart, ResponsiveContainer, Tooltip, XAxis, YAxis, CartesianGrid } from 'recharts'
import { Dna, Info } from 'lucide-react'
import api from '../../api/client'

export default function MovementDnaPage({ athleteId }: { athleteId?: number }) {
  const [dna, setDna] = useState<any>(null)
  const [selectedKey, setSelectedKey] = useState('front_knee_angle')

  useEffect(() => {
    const q = athleteId ? `?athleteId=${athleteId}` : ''
    api.get(`/movement-dna${q}`).then((r) => setDna(r.data)).catch(() => {})
  }, [athleteId])

  if (!dna) return <div className="card text-sm text-slate-400">Loading Movement DNA profile...</div>

  const entries = Object.entries(dna.signature || {}) as [string, any][]
  const active = dna.signature?.[selectedKey]
  const chartData = (active?.history || []).map((pt: any, idx: number) => ({
    session: `#${pt.analysisId}`,
    idx: idx + 1,
    value: pt.value,
    reliability: pt.confidence != null ? Math.round(pt.confidence * 100) : null,
  }))

  return (
    <div className="space-y-6">
      <div>
        <h1 className="text-2xl font-bold flex items-center gap-2">
          <Dna className="w-6 h-6 text-cyan-400" /> ATHLETIQ Movement DNA — {dna.athleteName}
        </h1>
        <p className="text-sm text-slate-400">
          Historical movement signature across {dna.completedSessionCount} completed session(s) ({dna.dominantHand}-handed).
        </p>
      </div>

      {/* Consistency Index Summary Banner */}
      <div className="card bg-slate-900 border-cyan-500/30 flex flex-wrap items-center justify-between gap-4">
        <div>
          <div className="text-xs uppercase text-cyan-400 font-semibold">ATHLETIQ Consistency Index</div>
          <div className="text-3xl font-bold mt-1">
            {dna.overallConsistencyScore != null ? `${dna.overallConsistencyScore} / 100` : 'Insufficient Data'}
          </div>
          <div className="text-xs text-slate-400 mt-1 font-mono">{dna.consistencyFormula}</div>
        </div>
        <div className="max-w-md text-xs text-slate-300 bg-slate-950 p-3 rounded-lg border border-slate-800">
          {dna.consistencyDisclaimer}
        </div>
      </div>

      {/* Interactive Metric Selector Cards */}
      <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-3">
        {entries.map(([key, item]) => (
          <button
            key={key}
            onClick={() => setSelectedKey(key)}
            className={`card text-left transition ${
              selectedKey === key ? 'border-cyan-400 bg-cyan-500/10' : 'hover:border-slate-700'
            }`}
          >
            <div className="text-xs text-slate-400 capitalize">{key.replace(/_/g, ' ')}</div>
            <div className="text-xl font-bold mt-1 font-mono">
              {item.latestValue != null ? item.latestValue : 'N/A'}
            </div>
            <div className="text-[11px] text-slate-400 mt-1">
              Reliable sessions: {item.sessionCountReliable}/{item.sessionCountTotal} | Avg conf:{' '}
              {item.avgReliability != null ? `${Math.round(item.avgReliability * 100)}%` : 'N/A'}
            </div>
          </button>
        ))}
      </div>

      {/* Trend Chart + Statistical Consistency Breakdown */}
      <div className="grid grid-cols-1 lg:grid-cols-3 gap-6">
        <div className="card lg:col-span-2 space-y-3">
          <h3 className="font-semibold capitalize">{selectedKey.replace(/_/g, ' ')} Trend</h3>
          {chartData.length > 0 ? (
            <div className="h-64">
              <ResponsiveContainer width="100%" height="100%">
                <LineChart data={chartData}>
                  <CartesianGrid strokeDasharray="3 3" stroke="#1e293b" />
                  <XAxis dataKey="session" stroke="#94a3b8" fontSize={12} />
                  <YAxis stroke="#94a3b8" fontSize={12} />
                  <Tooltip contentStyle={{ backgroundColor: '#0f172a', borderColor: '#334155' }} />
                  <Line type="monotone" dataKey="value" stroke="#22d3ee" strokeWidth={2.5} dot={{ r: 4 }} />
                </LineChart>
              </ResponsiveContainer>
            </div>
          ) : (
            <p className="text-sm text-slate-400 py-10 text-center">No measurements recorded for this metric yet.</p>
          )}
        </div>

        <div className="card space-y-3">
          <h3 className="font-semibold">Statistical Consistency Breakdown</h3>
          {active?.consistency ? (
            <div className="space-y-2 text-xs">
              <div className="flex justify-between bg-slate-950 p-2.5 rounded"><span>Sample Size (n)</span><span className="font-mono">{active.consistency.sampleSize}</span></div>
              <div className="flex justify-between bg-slate-950 p-2.5 rounded"><span>Mean</span><span className="font-mono">{active.consistency.mean ?? 'N/A'}</span></div>
              <div className="flex justify-between bg-slate-950 p-2.5 rounded"><span>Sample Std Dev (SD)</span><span className="font-mono">{active.consistency.stdDev ?? 'N/A'}</span></div>
              <div className="flex justify-between bg-slate-950 p-2.5 rounded"><span>Range</span><span className="font-mono">{active.consistency.range ?? 'N/A'}</span></div>
              <div className="flex justify-between bg-slate-950 p-2.5 rounded"><span>Coefficient of Variation</span><span className="font-mono">{active.consistency.cvPercent != null ? `${active.consistency.cvPercent}%` : 'N/A'}</span></div>
              <div className="flex justify-between bg-slate-950 p-2.5 rounded"><span>First → Latest Delta</span><span className="font-mono text-cyan-300">{active.trendDeltaFirstToLatest ?? 'N/A'}</span></div>
            </div>
          ) : (
            <p className="text-xs text-slate-400">Select a metric.</p>
          )}
        </div>
      </div>

      <div className="card text-xs text-slate-300 flex items-start gap-2 bg-slate-900/50">
        <Info className="w-4 h-4 text-cyan-400 shrink-0 mt-0.5" />
        <span>{dna.disclaimer}</span>
      </div>
    </div>
  )
}
