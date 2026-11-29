import React, { useEffect, useMemo, useRef, useState } from 'react'
import { Pause, Play, SkipBack, SkipForward } from 'lucide-react'
import { getVideoStreamUrl } from '../api/client'

interface FrameData {
  frameNumber: number
  timestampSec: number
  landmarks: { landmarkName: string; x: number | null; y: number | null; visibility: number | null; reliabilityTier: string }[]
  jointAngles: Record<string, number | null>
}

interface MovementEvent {
  eventId: number
  eventType: string
  label: string
  frameNumber: number
  timestampSec: number
  description: string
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

export default function VideoReplayPlayer({
  videoId,
  hasAnnotatedVideo,
  fps,
  frames,
  events,
}: {
  videoId: number
  hasAnnotatedVideo: boolean
  fps: number
  frames: FrameData[]
  events: MovementEvent[]
}) {
  const videoRef = useRef<HTMLVideoElement | null>(null)
  const [useAnnotated, setUseAnnotated] = useState(hasAnnotatedVideo)
  const [playing, setPlaying] = useState(false)
  const [speed, setSpeed] = useState(1)
  const [currentIdx, setCurrentIdx] = useState(0)
  const [selectedJoint, setSelectedJoint] = useState<string>('left_knee')

  const frame = frames[currentIdx] || null
  const streamUrl = useMemo(() => getVideoStreamUrl(videoId, useAnnotated), [videoId, useAnnotated])

  useEffect(() => {
    if (videoRef.current) {
      videoRef.current.playbackRate = speed
    }
  }, [speed])

  const syncFromVideoTime = () => {
    if (!videoRef.current || frames.length === 0) return
    const t = videoRef.current.currentTime
    let bestIdx = 0
    let bestDist = Infinity
    for (let i = 0; i < frames.length; i++) {
      const d = Math.abs(frames[i].timestampSec - t)
      if (d < bestDist) {
        bestDist = d
        bestIdx = i
      }
    }
    setCurrentIdx(bestIdx)
  }

  const jumpToFrameIndex = (idx: number) => {
    const clamped = Math.max(0, Math.min(frames.length - 1, idx))
    setCurrentIdx(clamped)
    if (videoRef.current && frames[clamped]) {
      videoRef.current.currentTime = frames[clamped].timestampSec
    }
  }

  const togglePlay = () => {
    if (!videoRef.current) return
    if (videoRef.current.paused) {
      videoRef.current.play().catch(() => {})
      setPlaying(true)
    } else {
      videoRef.current.pause()
      setPlaying(false)
    }
  }

  const lmMap = useMemo(() => {
    if (!frame) return {}
    return Object.fromEntries(frame.landmarks.map((l) => [l.landmarkName, l]))
  }, [frame])

  const selectedLm = lmMap[selectedJoint]
  const relatedAngleKey =
    selectedJoint.includes('knee') ? `${selectedJoint}_angle`
    : selectedJoint.includes('elbow') ? `${selectedJoint}_angle`
    : selectedJoint.includes('hip') ? `${selectedJoint}_angle`
    : null

  return (
    <div className="space-y-4">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <div className="flex items-center gap-2">
          <button
            onClick={() => setUseAnnotated(false)}
            className={!useAnnotated ? 'btn-primary text-xs' : 'btn-secondary text-xs'}
          >
            Original Video
          </button>
          <button
            disabled={!hasAnnotatedVideo}
            onClick={() => setUseAnnotated(true)}
            className={useAnnotated ? 'btn-primary text-xs' : 'btn-secondary text-xs'}
          >
            Annotated Pose Video
          </button>
        </div>

        <div className="flex items-center gap-2">
          {[0.25, 0.5, 1].map((r) => (
            <button
              key={r}
              onClick={() => setSpeed(r)}
              className={`px-2.5 py-1 rounded text-xs font-medium border ${
                speed === r ? 'bg-cyan-500 text-slate-950 border-cyan-400' : 'bg-slate-800 text-slate-300 border-slate-700'
              }`}
            >
              {r}x
            </button>
          ))}
        </div>
      </div>

      <div className="grid grid-cols-1 lg:grid-cols-3 gap-4">
        {/* Video + Synchronized Overlay */}
        <div className="lg:col-span-2 bg-slate-950 border border-slate-800 rounded-xl p-3">
          <div className="relative aspect-video bg-black rounded-lg overflow-hidden">
            <video
              ref={videoRef}
              src={streamUrl}
              onTimeUpdate={syncFromVideoTime}
              onEnded={() => setPlaying(false)}
              className="w-full h-full object-contain"
              controls={false}
            />
            {frame && (
              <svg viewBox="0 0 100 100" preserveAspectRatio="none" className="absolute inset-0 w-full h-full pointer-events-none">
                {EDGES.map(([a, b]) => {
                  const la = lmMap[a]
                  const lb = lmMap[b]
                  if (!la || !lb || la.x == null || la.y == null || lb.x == null || lb.y == null) return null
                  return (
                    <line
                      key={`${a}-${b}`}
                      x1={la.x * 100}
                      y1={la.y * 100}
                      x2={lb.x * 100}
                      y2={lb.y * 100}
                      stroke="#22d3ee"
                      strokeWidth="0.6"
                    />
                  )
                })}
                {frame.landmarks.map((lm) =>
                  lm.x != null && lm.y != null ? (
                    <circle
                      key={lm.landmarkName}
                      cx={lm.x * 100}
                      cy={lm.y * 100}
                      r={lm.landmarkName === selectedJoint ? 1.5 : 0.9}
                      fill={
                        lm.reliabilityTier === 'HIGH'
                          ? '#22c55e'
                          : lm.reliabilityTier === 'MEDIUM'
                          ? '#f59e0b'
                          : '#f43f5e'
                      }
                    />
                  ) : null
                )}
              </svg>
            )}
          </div>

          <div className="mt-3 flex flex-wrap items-center gap-3">
            <button onClick={() => jumpToFrameIndex(currentIdx - 1)} className="btn-secondary p-2" title="Previous Frame">
              <SkipBack className="w-4 h-4" />
            </button>
            <button onClick={togglePlay} className="btn-primary px-4 py-2">
              {playing ? <Pause className="w-4 h-4" /> : <Play className="w-4 h-4" />}
              <span>{playing ? 'Pause' : 'Play'}</span>
            </button>
            <button onClick={() => jumpToFrameIndex(currentIdx + 1)} className="btn-secondary p-2" title="Next Frame">
              <SkipForward className="w-4 h-4" />
            </button>

            <input
              type="range"
              min={0}
              max={Math.max(0, frames.length - 1)}
              value={currentIdx}
              onChange={(e) => jumpToFrameIndex(Number(e.target.value))}
              className="flex-1 accent-cyan-400"
            />
            <span className="text-xs font-mono text-slate-300">
              Frame {frame?.frameNumber ?? 0} ({frame?.timestampSec ?? 0}s) @ {fps}fps
            </span>
          </div>
        </div>

        {/* Selected Frame Joint Inspector & Movement Events */}
        <div className="space-y-3">
          <div className="bg-slate-950 border border-slate-800 rounded-xl p-3 space-y-2">
            <div className="text-xs font-semibold text-cyan-400 uppercase">Selected Frame Joint Angles</div>
            {frame ? (
              <div className="grid grid-cols-2 gap-2 text-xs">
                {Object.entries(frame.jointAngles).map(([k, v]) => (
                  <button
                    key={k}
                    onClick={() => setSelectedJoint(k.replace('_angle', ''))}
                    className={`p-2 rounded border text-left ${
                      selectedJoint === k.replace('_angle', '')
                        ? 'bg-cyan-500/15 border-cyan-500/50'
                        : 'bg-slate-900 border-slate-800'
                    }`}
                  >
                    <div className="text-slate-400 capitalize">{k.replace(/_/g, ' ')}</div>
                    <div className="font-mono font-semibold">{v != null ? `${v}°` : 'Unreliable'}</div>
                  </button>
                ))}
              </div>
            ) : (
              <p className="text-xs text-slate-500">No frame pose measurements available.</p>
            )}

            {selectedLm && (
              <div className="mt-2 p-2.5 rounded bg-slate-900 text-xs space-y-1">
                <div className="font-semibold capitalize">{selectedJoint.replace('_', ' ')} Inspection</div>
                <div>Visibility: {selectedLm.visibility != null ? `${Math.round(selectedLm.visibility * 100)}%` : 'N/A'} ({selectedLm.reliabilityTier})</div>
                {relatedAngleKey && frame?.jointAngles[relatedAngleKey] != null && (
                  <div>Angle: {frame.jointAngles[relatedAngleKey]}°</div>
                )}
              </div>
            )}
          </div>

          <div className="bg-slate-950 border border-slate-800 rounded-xl p-3 space-y-2">
            <div className="text-xs font-semibold text-cyan-400 uppercase">Highlighted Movement Events</div>
            {events.length === 0 ? (
              <p className="text-xs text-slate-500">No movement events recorded.</p>
            ) : (
              <div className="space-y-1.5 max-h-48 overflow-y-auto">
                {events.map((ev) => (
                  <button
                    key={ev.eventId}
                    onClick={() => {
                      const idx = frames.findIndex((f) => f.frameNumber >= ev.frameNumber)
                      if (idx >= 0) jumpToFrameIndex(idx)
                    }}
                    className="w-full text-left p-2 rounded bg-slate-900 hover:bg-slate-800 border border-slate-800 text-xs"
                  >
                    <div className="flex justify-between font-semibold text-slate-200">
                      <span>{ev.label}</span>
                      <span className="font-mono text-cyan-400">{ev.timestampSec}s</span>
                    </div>
                    <div className="text-slate-400 mt-0.5">{ev.description}</div>
                  </button>
                ))}
              </div>
            )}
          </div>
        </div>
      </div>
    </div>
  )
}
