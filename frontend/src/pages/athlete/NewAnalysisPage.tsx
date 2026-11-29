import React, { useEffect, useState } from 'react'
import { useNavigate } from 'react-router-dom'
import { AlertTriangle, Camera, CheckCircle2, Loader2, Play, Upload, XCircle } from 'lucide-react'
import api from '../../api/client'

export default function NewAnalysisPage() {
  const navigate = useNavigate()
  const [sports, setSports] = useState<any[]>([])
  const [activities, setActivities] = useState<any[]>([])
  const [sportId, setSportId] = useState<number>(1)
  const [activityId, setActivityId] = useState<number>(1)
  const [file, setFile] = useState<File | null>(null)
  const [consent, setConsent] = useState(false)
  const [uploadedVideo, setUploadedVideo] = useState<any>(null)
  const [analysisJob, setAnalysisJob] = useState<any>(null)
  const [error, setError] = useState('')
  const [uploading, setUploading] = useState(false)

  useEffect(() => {
    api.get('/sports').then((r) => setSports(r.data)).catch(() => {})
  }, [])

  useEffect(() => {
    api.get(`/sports/${sportId}/activities`).then((r) => {
      setActivities(r.data)
      if (r.data.length > 0) setActivityId(r.data[0].activityId)
    }).catch(() => {})
  }, [sportId])

  useEffect(() => {
    if (!analysisJob || analysisJob.status === 'COMPLETED' || analysisJob.status === 'FAILED') return
    const timer = setInterval(async () => {
      try {
        const { data } = await api.get(`/analysis/${analysisJob.analysisId}/status`)
        setAnalysisJob(data)
        if (data.status === 'COMPLETED') {
          clearInterval(timer)
          navigate(`/athlete/analysis/${data.analysisId}`)
        }
      } catch {
        clearInterval(timer)
      }
    }, 1500)
    return () => clearInterval(timer)
  }, [analysisJob, navigate])

  const uploadAndPrecheck = async (e: React.FormEvent) => {
    e.preventDefault()
    setError('')
    if (!file) return setError('Please select an MP4 or MOV video file.')
    if (!consent) return setError('You must accept video processing consent before uploading.')

    setUploading(true)
    try {
      const form = new FormData()
      form.append('file', file)
      form.append('consentAccepted', String(consent))
      const { data } = await api.post('/videos/upload', form, {
        headers: { 'Content-Type': 'multipart/form-data' },
      })
      setUploadedVideo(data)
    } catch (err: any) {
      setError(err.response?.data?.error || 'Upload failed.')
    } finally {
      setUploading(false)
    }
  }

  const startAnalysis = async () => {
    if (!uploadedVideo) return
    setError('')
    try {
      const { data } = await api.post(`/analysis/start/${uploadedVideo.videoId}?activityId=${activityId}`)
      setAnalysisJob(data)
    } catch (err: any) {
      setError(err.response?.data?.error || 'Failed to start analysis.')
    }
  }

  const rerunPrecheck = async () => {
    if (!uploadedVideo) return
    setError('')
    try {
      const { data } = await api.post(`/videos/${uploadedVideo.videoId}/precheck`)
      setUploadedVideo(data)
    } catch (err: any) {
      setError(err.response?.data?.error || 'Camera precheck failed.')
    }
  }

  const selectedActivity = activities.find((a) => a.activityId === activityId)
  const quality = uploadedVideo?.cameraQuality

  return (
    <div className="space-y-6 max-w-4xl">
      <div>
        <h1 className="text-2xl font-bold">New Video Analysis & Smart Camera Assistant</h1>
        <p className="text-sm text-slate-400">
          Upload a recorded practice video, inspect Smart Camera Setup readiness checks, and launch pose analysis.
        </p>
      </div>

      {error && <div className="p-3 rounded-lg bg-rose-500/15 border border-rose-500/30 text-rose-300 text-sm">{error}</div>}

      <form onSubmit={uploadAndPrecheck} className="card space-y-4">
        <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
          <div>
            <label className="block text-xs font-medium text-slate-300 mb-1">Sport</label>
            <select value={sportId} onChange={(e) => setSportId(Number(e.target.value))} className="input-field">
              {sports.map((s) => (
                <option key={s.sportId} value={s.sportId}>{s.sportName}</option>
              ))}
            </select>
          </div>
          <div>
            <label className="block text-xs font-medium text-slate-300 mb-1">Activity</label>
            <select value={activityId} onChange={(e) => setActivityId(Number(e.target.value))} className="input-field">
              {activities.map((a) => (
                <option key={a.activityId} value={a.activityId}>
                  {a.activityName} {a.isImplemented ? '(Validated)' : '(Future Module)'}
                </option>
              ))}
            </select>
          </div>
        </div>

        {selectedActivity && !selectedActivity.isImplemented && (
          <div className="p-3 rounded-lg bg-amber-500/15 border border-amber-500/30 text-amber-300 text-xs">
            Note: {selectedActivity.activityName} is a configurable future module. Select Cricket → Cricket Batting for validated analysis.
          </div>
        )}

        <div>
          <label className="block text-xs font-medium text-slate-300 mb-1">Video File (MP4 or MOV, max 250 MB)</label>
          <input
            type="file"
            accept=".mp4,.mov,video/mp4,video/quicktime"
            onChange={(e) => setFile(e.target.files?.[0] || null)}
            className="input-field"
          />
        </div>

        <label className="flex items-start gap-2.5 text-xs text-slate-300 cursor-pointer">
          <input type="checkbox" checked={consent} onChange={(e) => setConsent(e.target.checked)} className="mt-0.5 accent-cyan-500" />
          <span>
            I consent to private storage and AI pose-estimation processing of this video within ATHLETIQ AI. I understand that 2D video measurements are coaching proxies and not medical advice.
          </span>
        </label>

        <button type="submit" disabled={uploading} className="btn-primary">
          {uploading ? <Loader2 className="w-4 h-4 animate-spin" /> : <Upload className="w-4 h-4" />}
          <span>{uploading ? 'Uploading & Running Camera Check...' : 'Upload & Run Smart Camera Check'}</span>
        </button>
      </form>

      {/* Smart Camera Setup Assistant Checklist */}
      {uploadedVideo && (
        <div className="card space-y-4">
          <div className="flex flex-wrap items-center justify-between gap-2">
            <h2 className="font-semibold flex items-center gap-2">
              <Camera className="w-5 h-5 text-cyan-400" />
              Smart Camera Setup Assistant Checklist
            </h2>
            {quality?.overall_status && (
              <span
                className={`px-3 py-1 rounded-full text-xs font-semibold ${
                  quality.overall_status === 'READY'
                    ? 'bg-emerald-500/20 text-emerald-300'
                    : quality.overall_status === 'READY_WITH_WARNINGS'
                    ? 'bg-amber-500/20 text-amber-300'
                    : 'bg-rose-500/20 text-rose-300'
                }`}
              >
                {quality.overall_status}
              </span>
            )}
          </div>

          {quality?.checks ? (
            <>
              <div className="text-xs text-slate-400">
                Orientation: <span className="text-slate-200 font-medium">{quality.orientation}</span> | Detected Camera Angle:{' '}
                <span className="text-slate-200 font-medium">{quality.estimated_camera_angle}</span> | Duration:{' '}
                <span className="text-slate-200 font-medium">{quality.duration_sec}s</span>
              </div>
              <div className="grid grid-cols-1 md:grid-cols-2 gap-3">
                {quality.checks.map((c: any) => (
                  <div key={c.check_key} className="bg-slate-950 border border-slate-800 rounded-lg p-3 text-xs space-y-1">
                    <div className="flex items-center justify-between">
                      <span className="font-semibold text-slate-200">{c.label}</span>
                      {c.status === 'PASS' ? (
                        <CheckCircle2 className="w-4 h-4 text-emerald-400" />
                      ) : c.status === 'WARN' ? (
                        <AlertTriangle className="w-4 h-4 text-amber-400" />
                      ) : (
                        <XCircle className="w-4 h-4 text-rose-400" />
                      )}
                    </div>
                    <div className="font-mono text-cyan-300">{c.measured_value}</div>
                    <div className="text-slate-400">{c.guidance}</div>
                  </div>
                ))}
              </div>
              {quality.limitations && (
                <div className="text-[11px] text-slate-400 bg-slate-950 p-2.5 rounded border border-slate-800">
                  {quality.limitations.join(' ')}
                </div>
              )}
            </>
          ) : (
            <div className="text-xs text-amber-300">
              Smart Camera Precheck returned status: {quality?.overall_status || 'Unavailable'}. Ensure the Python AI service is running on port 8001.
            </div>
          )}

          <div className="pt-2 flex flex-wrap items-center gap-3">
            <button
              type="button"
              onClick={rerunPrecheck}
              className="btn-secondary text-xs"
            >
              Re-run Camera Check
            </button>
            <button
              onClick={startAnalysis}
              disabled={!selectedActivity?.isImplemented || (!!analysisJob && analysisJob.status !== 'FAILED')}
              className="btn-primary"
            >
              <Play className="w-4 h-4" />
              <span>{analysisJob?.status === 'FAILED' ? 'Retry AI Movement Analysis' : 'Start AI Movement Analysis'}</span>
            </button>
          </div>
        </div>
      )}

      {analysisJob && (
        <div className="card space-y-2">
          <div className="flex items-center justify-between text-sm font-semibold">
            <span>Analysis Job #{analysisJob.analysisId}</span>
            <span className="text-cyan-400">{analysisJob.status} ({analysisJob.progressPercent}%)</span>
          </div>
          <div className="w-full bg-slate-800 rounded-full h-2 overflow-hidden">
            <div className="bg-cyan-400 h-2 transition-all" style={{ width: `${analysisJob.progressPercent || 5}%` }} />
          </div>
          {analysisJob.errorMessage && (
            <div className="text-xs text-rose-400">{analysisJob.errorMessage}</div>
          )}
        </div>
      )}
    </div>
  )
}
