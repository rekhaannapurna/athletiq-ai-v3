import React, { useState } from 'react'
import { Link, useNavigate } from 'react-router-dom'
import { useAuth } from '../../context/AuthContext'

export default function RegisterPage() {
  const { register } = useAuth()
  const navigate = useNavigate()
  const [form, setForm] = useState({
    fullName: '',
    email: '',
    password: '',
    role: 'ATHLETE',
    preferredSport: 'Cricket',
    experienceLevel: 'INTERMEDIATE',
    dominantHand: 'RIGHT',
    specialization: 'Cricket Batting',
    qualification: 'Certified Coach',
  })
  const [error, setError] = useState('')
  const [loading, setLoading] = useState(false)

  const submit = async (e: React.FormEvent) => {
    e.preventDefault()
    setError('')
    setLoading(true)
    try {
      const user = await register(form)
      if (user.role === 'COACH') navigate('/coach/overview')
      else if (user.role === 'ADMIN') navigate('/admin/overview')
      else navigate('/athlete/overview')
    } catch (err: any) {
      setError(err.response?.data?.error || 'Registration failed.')
    } finally {
      setLoading(false)
    }
  }

  return (
    <div className="min-h-screen bg-slate-950 flex items-center justify-center p-4">
      <div className="card w-full max-w-md space-y-5">
        <div>
          <Link to="/" className="text-cyan-400 font-bold text-lg">ATHLETIQ AI</Link>
          <h1 className="text-2xl font-bold mt-2">Create your account</h1>
        </div>
        {error && <div className="p-3 rounded-lg bg-rose-500/15 border border-rose-500/30 text-rose-300 text-sm">{error}</div>}
        <form onSubmit={submit} className="space-y-3">
          <div>
            <label className="block text-xs font-medium text-slate-300 mb-1">Full Name</label>
            <input required value={form.fullName} onChange={(e) => setForm({ ...form, fullName: e.target.value })} className="input-field" />
          </div>
          <div>
            <label className="block text-xs font-medium text-slate-300 mb-1">Email</label>
            <input type="email" required value={form.email} onChange={(e) => setForm({ ...form, email: e.target.value })} className="input-field" />
          </div>
          <div>
            <label className="block text-xs font-medium text-slate-300 mb-1">Password (min 6 chars)</label>
            <input type="password" required minLength={6} value={form.password} onChange={(e) => setForm({ ...form, password: e.target.value })} className="input-field" />
          </div>
          <div className="grid grid-cols-2 gap-3">
            <div>
              <label className="block text-xs font-medium text-slate-300 mb-1">Role</label>
              <select value={form.role} onChange={(e) => setForm({ ...form, role: e.target.value })} className="input-field">
                <option value="ATHLETE">Athlete</option>
                <option value="COACH">Coach</option>
              </select>
            </div>
            {form.role === 'ATHLETE' ? (
              <div>
                <label className="block text-xs font-medium text-slate-300 mb-1">Dominant Hand</label>
                <select value={form.dominantHand} onChange={(e) => setForm({ ...form, dominantHand: e.target.value })} className="input-field">
                  <option value="RIGHT">Right-Handed</option>
                  <option value="LEFT">Left-Handed</option>
                </select>
              </div>
            ) : (
              <div>
                <label className="block text-xs font-medium text-slate-300 mb-1">Specialization</label>
                <input value={form.specialization} onChange={(e) => setForm({ ...form, specialization: e.target.value })} className="input-field" />
              </div>
            )}
          </div>
          <button type="submit" disabled={loading} className="btn-primary w-full py-2.5 mt-2">
            {loading ? 'Creating account...' : 'Register'}
          </button>
        </form>
        <p className="text-xs text-slate-400 text-center">
          Already registered? <Link to="/login" className="text-cyan-400 hover:underline">Sign In</Link>
        </p>
      </div>
    </div>
  )
}
