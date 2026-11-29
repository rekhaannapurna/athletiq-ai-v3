import React, { useEffect, useState } from 'react'
import api from '../../api/client'
import { useAuth } from '../../context/AuthContext'

export default function ProfilePage() {
  const { logout } = useAuth()
  const [profile, setProfile] = useState<any>(null)
  const [msg, setMsg] = useState('')

  useEffect(() => {
    api.get('/users/profile').then((r) => setProfile(r.data)).catch(() => {})
  }, [])

  const save = async (e: React.FormEvent) => {
    e.preventDefault()
    const { data } = await api.put('/users/profile', profile)
    setProfile(data)
    setMsg('Profile saved.')
  }

  const deleteMyData = async () => {
    if (!confirm('Delete all your uploaded videos and analysis records permanently?')) return
    const { data } = await api.delete('/users/me/data')
    setMsg(data.message)
  }

  if (!profile) return <div className="card text-sm text-slate-400">Loading profile...</div>

  return (
    <div className="space-y-6 max-w-2xl">
      <h1 className="text-2xl font-bold">Profile & Privacy Settings</h1>
      {msg && <div className="p-3 rounded bg-emerald-500/15 border border-emerald-500/30 text-emerald-300 text-xs">{msg}</div>}
      <form onSubmit={save} className="card space-y-4">
        <div>
          <label className="block text-xs text-slate-300 mb-1">Full Name</label>
          <input value={profile.fullName || ''} onChange={(e) => setProfile({ ...profile, fullName: e.target.value })} className="input-field" />
        </div>
        {profile.role === 'ATHLETE' && (
          <div className="grid grid-cols-2 gap-3">
            <div>
              <label className="block text-xs text-slate-300 mb-1">Preferred Sport</label>
              <input value={profile.preferredSport || ''} onChange={(e) => setProfile({ ...profile, preferredSport: e.target.value })} className="input-field" />
            </div>
            <div>
              <label className="block text-xs text-slate-300 mb-1">Dominant Hand</label>
              <select value={profile.dominantHand || 'RIGHT'} onChange={(e) => setProfile({ ...profile, dominantHand: e.target.value })} className="input-field">
                <option value="RIGHT">Right-Handed</option>
                <option value="LEFT">Left-Handed</option>
              </select>
            </div>
            <div>
              <label className="block text-xs text-slate-300 mb-1">Age</label>
              <input type="number" value={profile.age || ''} onChange={(e) => setProfile({ ...profile, age: Number(e.target.value) })} className="input-field" />
            </div>
            <div>
              <label className="block text-xs text-slate-300 mb-1">Height (cm)</label>
              <input type="number" value={profile.heightCm || ''} onChange={(e) => setProfile({ ...profile, heightCm: Number(e.target.value) })} className="input-field" />
            </div>
          </div>
        )}
        {profile.role === 'COACH' && (
          <div className="grid grid-cols-2 gap-3">
            <div>
              <label className="block text-xs text-slate-300 mb-1">Specialization</label>
              <input value={profile.specialization || ''} onChange={(e) => setProfile({ ...profile, specialization: e.target.value })} className="input-field" />
            </div>
            <div>
              <label className="block text-xs text-slate-300 mb-1">Qualification</label>
              <input value={profile.qualification || ''} onChange={(e) => setProfile({ ...profile, qualification: e.target.value })} className="input-field" />
            </div>
          </div>
        )}
        <button type="submit" className="btn-primary">Save Changes</button>
      </form>

      {profile.role === 'ATHLETE' && (
        <div className="card border-rose-900/50 space-y-2">
          <div className="text-sm font-semibold text-rose-300">Privacy & Data Deletion</div>
          <p className="text-xs text-slate-400">Delete all your uploaded video files, pose records, and analysis results from ATHLETIQ AI.</p>
          <button onClick={deleteMyData} className="btn-secondary text-rose-300 text-xs">Delete My Videos & Analysis Data</button>
        </div>
      )}
    </div>
  )
}
