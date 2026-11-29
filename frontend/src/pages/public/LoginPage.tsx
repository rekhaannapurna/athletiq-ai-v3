import React, { useState } from 'react'
import { Link, useNavigate } from 'react-router-dom'
import { useAuth } from '../../context/AuthContext'

export default function LoginPage() {
  const { login } = useAuth()
  const navigate = useNavigate()
  const [email, setEmail] = useState('')
  const [password, setPassword] = useState('')
  const [error, setError] = useState('')
  const [loading, setLoading] = useState(false)

  const submit = async (e: React.FormEvent) => {
    e.preventDefault()
    setError('')
    setLoading(true)
    try {
      const user = await login(email, password)
      if (user.role === 'COACH') navigate('/coach/overview')
      else if (user.role === 'ADMIN') navigate('/admin/overview')
      else navigate('/athlete/overview')
    } catch (err: any) {
      setError(err.response?.data?.error || 'Login failed. Check your credentials.')
    } finally {
      setLoading(false)
    }
  }

  const fillDemo = (em: string, pw: string) => {
    setEmail(em)
    setPassword(pw)
  }

  return (
    <div className="min-h-screen bg-slate-950 flex items-center justify-center p-4">
      <div className="card w-full max-w-md space-y-5">
        <div>
          <Link to="/" className="text-cyan-400 font-bold text-lg">ATHLETIQ AI</Link>
          <h1 className="text-2xl font-bold mt-2">Sign in to your account</h1>
          <p className="text-sm text-slate-400">Access your athlete, coach, or admin workspace.</p>
        </div>

        {error && <div className="p-3 rounded-lg bg-rose-500/15 border border-rose-500/30 text-rose-300 text-sm">{error}</div>}

        <form onSubmit={submit} className="space-y-4">
          <div>
            <label className="block text-xs font-medium text-slate-300 mb-1">Email</label>
            <input type="email" required value={email} onChange={(e) => setEmail(e.target.value)} className="input-field" />
          </div>
          <div>
            <label className="block text-xs font-medium text-slate-300 mb-1">Password</label>
            <input type="password" required value={password} onChange={(e) => setPassword(e.target.value)} className="input-field" />
          </div>
          <button type="submit" disabled={loading} className="btn-primary w-full py-2.5">
            {loading ? 'Signing in...' : 'Sign In'}
          </button>
        </form>

        <div className="border-t border-slate-800 pt-4 space-y-2">
          <div className="text-xs text-slate-400 font-medium">Demo Quick-Fill Accounts:</div>
          <div className="grid grid-cols-3 gap-2">
            <button type="button" onClick={() => fillDemo('athlete@athletiq.ai', 'Athlete@123')} className="btn-secondary text-xs py-1.5">Athlete</button>
            <button type="button" onClick={() => fillDemo('coach@athletiq.ai', 'Coach@123')} className="btn-secondary text-xs py-1.5">Coach</button>
            <button type="button" onClick={() => fillDemo('admin@athletiq.ai', 'Admin@123')} className="btn-secondary text-xs py-1.5">Admin</button>
          </div>
        </div>

        <p className="text-xs text-slate-400 text-center">
          New here? <Link to="/register" className="text-cyan-400 hover:underline">Create an account</Link>
        </p>
      </div>
    </div>
  )
}
