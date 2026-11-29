import React, { useState } from 'react'

export interface ConfidenceLandmark {
  landmarkName: string
  avgVisibility: number | null
  reliabilityTier: 'HIGH' | 'MEDIUM' | 'LOW' | 'NOT_AVAILABLE'
  sampleCount: number
  associatedFrame: number | null
  sampleX: number | null
  sampleY: number | null
  relevantJoints?: string[]
  reliabilityExplanation: string
}

const DEFAULT_COORDS: Record<string, [number, number]> = {
  nose: [130, 36],
  left_shoulder: [162, 82],
  right_shoulder: [98, 82],
  left_elbow: [184, 134],
  right_elbow: [76, 134],
  left_wrist: [194, 182],
  right_wrist: [66, 182],
  left_hip: [152, 168],
  right_hip: [108, 168],
  left_knee: [158, 240],
  right_knee: [102, 240],
  left_ankle: [162, 310],
  right_ankle: [98, 310],
}

const EDGES: [string, string][] = [
  ['left_shoulder', 'right_shoulder'],
  ['left_shoulder', 'left_elbow'],
  ['left_elbow', 'left_wrist'],
  ['right_shoulder', 'right_elbow'],
  ['right_elbow', 'right_wrist'],
  ['left_shoulder', 'left_hip'],
  ['right_shoulder', 'right_hip'],
  ['left_hip', 'right_hip'],
  ['left_hip', 'left_knee'],
  ['left_knee', 'left_ankle'],
  ['right_hip', 'right_knee'],
  ['right_knee', 'right_ankle'],
]

const TIER_COLOR: Record<string, string> = {
  HIGH: '#22c55e',
  MEDIUM: '#f59e0b',
  LOW: '#f43f5e',
  NOT_AVAILABLE: '#64748b',
}

export default function ConfidenceSkeletonSVG({
  landmarks,
  metrics,
}: {
  landmarks: ConfidenceLandmark[]
  metrics?: any[]
}) {
  const map = Object.fromEntries(landmarks.map((l) => [l.landmarkName, l]))
  const [selected, setSelected] = useState<ConfidenceLandmark | null>(landmarks[0] || null)

  return (
    <div className="grid grid-cols-1 md:grid-cols-2 gap-5 items-start">
      <div className="bg-slate-950 border border-slate-800 rounded-xl p-4 flex flex-col items-center">
        <div className="flex flex-wrap gap-3 text-xs mb-3">
          <span className="flex items-center gap-1.5"><span className="w-2.5 h-2.5 rounded-full bg-green-500" /> HIGH (Clearly visible)</span>
          <span className="flex items-center gap-1.5"><span className="w-2.5 h-2.5 rounded-full bg-amber-500" /> MEDIUM (Uncertain)</span>
          <span className="flex items-center gap-1.5"><span className="w-2.5 h-2.5 rounded-full bg-rose-500" /> LOW (Unreliable)</span>
          <span className="flex items-center gap-1.5"><span className="w-2.5 h-2.5 rounded-full bg-slate-500" /> NOT AVAILABLE</span>
        </div>

        <svg viewBox="0 0 260 350" className="w-60 h-80">
          {EDGES.map(([a, b]) => {
            const pa = DEFAULT_COORDS[a]
            const pb = DEFAULT_COORDS[b]
            return (
              <line
                key={`${a}-${b}`}
                x1={pa[0]}
                y1={pa[1]}
                x2={pb[0]}
                y2={pb[1]}
                stroke="#334155"
                strokeWidth="4"
                strokeLinecap="round"
              />
            )
          })}
          {Object.entries(DEFAULT_COORDS).map(([name, [cx, cy]]) => {
            const lm = map[name]
            const tier = lm?.reliabilityTier || 'NOT_AVAILABLE'
            const isSel = selected?.landmarkName === name
            return (
              <g
                key={name}
                onClick={() => lm && setSelected(lm)}
                className="cursor-pointer"
              >
                <circle
                  cx={cx}
                  cy={cy}
                  r={isSel ? 10 : 7}
                  fill={TIER_COLOR[tier]}
                  stroke={isSel ? '#38bdf8' : '#0f172a'}
                  strokeWidth={isSel ? 3 : 2}
                />
              </g>
            )
          })}
        </svg>
        <p className="text-xs text-slate-400 mt-1">Click any body landmark to inspect detection reliability.</p>
      </div>

      <div className="bg-slate-950 border border-slate-800 rounded-xl p-4 space-y-3">
        {selected ? (
          <>
            <div className="flex items-center justify-between">
              <h4 className="font-semibold text-base capitalize">{selected.landmarkName.replace('_', ' ')}</h4>
              <span
                className="px-2.5 py-0.5 rounded-full text-xs font-semibold"
                style={{
                  backgroundColor: `${TIER_COLOR[selected.reliabilityTier]}25`,
                  color: TIER_COLOR[selected.reliabilityTier],
                }}
              >
                {selected.reliabilityTier}
              </span>
            </div>

            <div className="grid grid-cols-2 gap-3 text-xs">
              <div className="bg-slate-900 rounded-lg p-2.5">
                <div className="text-slate-400">Visibility Score</div>
                <div className="font-semibold text-sm mt-0.5">
                  {selected.avgVisibility != null ? `${Math.round(selected.avgVisibility * 100)}%` : 'Not Available'}
                </div>
              </div>
              <div className="bg-slate-900 rounded-lg p-2.5">
                <div className="text-slate-400">Best Associated Frame</div>
                <div className="font-semibold text-sm mt-0.5">
                  {selected.associatedFrame != null ? `Frame #${selected.associatedFrame}` : 'N/A'}
                </div>
              </div>
              <div className="bg-slate-900 rounded-lg p-2.5 col-span-2">
                <div className="text-slate-400">Normalized Image Coordinates (x, y)</div>
                <div className="font-mono text-xs mt-0.5">
                  {selected.sampleX != null && selected.sampleY != null
                    ? `(${selected.sampleX}, ${selected.sampleY})`
                    : 'Not Available (excluded, never treated as 0)'}
                </div>
              </div>
            </div>

            <div className="text-xs text-slate-300 bg-slate-900/70 p-3 rounded-lg border border-slate-800">
              <span className="font-semibold text-slate-200">Reliability Explanation: </span>
              {selected.reliabilityExplanation}
            </div>

            {metrics && metrics.length > 0 && (
              <div className="text-xs">
                <div className="text-slate-400 font-medium mb-1">Associated Session Measurements</div>
                <div className="space-y-1">
                  {metrics.slice(0, 4).map((m) => (
                    <div key={m.metricName} className="flex justify-between bg-slate-900/60 px-2.5 py-1.5 rounded">
                      <span>{m.metricLabel}</span>
                      <span className="font-mono">
                        {m.isReliable && m.metricValue != null ? `${m.metricValue} ${m.unit}` : 'Unreliable / Omitted'}
                      </span>
                    </div>
                  ))}
                </div>
              </div>
            )}
          </>
        ) : (
          <p className="text-sm text-slate-400">No landmark confidence data available.</p>
        )}
      </div>
    </div>
  )
}
