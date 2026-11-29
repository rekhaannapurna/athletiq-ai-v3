import React, { createContext, useContext, useState } from 'react'
import api from '../api/client'

export interface AuthUser {
  token: string
  userId: number
  fullName: string
  email: string
  role: 'ATHLETE' | 'COACH' | 'ADMIN'
  athleteId?: number | null
  coachId?: number | null
}

interface AuthContextType {
  user: AuthUser | null
  login: (email: string, password: string) => Promise<AuthUser>
  register: (payload: Record<string, unknown>) => Promise<AuthUser>
  logout: () => Promise<void>
}

const AuthContext = createContext<AuthContextType | null>(null)

export function AuthProvider({ children }: { children: React.ReactNode }) {
  const [user, setUser] = useState<AuthUser | null>(() => {
    const raw = localStorage.getItem('athletiq_user')
    return raw ? JSON.parse(raw) : null
  })

  const saveSession = (data: AuthUser) => {
    localStorage.setItem('athletiq_token', data.token)
    localStorage.setItem('athletiq_user', JSON.stringify(data))
    setUser(data)
  }

  const login = async (email: string, password: string) => {
    const { data } = await api.post<AuthUser>('/auth/login', { email, password })
    saveSession(data)
    return data
  }

  const register = async (payload: Record<string, unknown>) => {
    const { data } = await api.post<AuthUser>('/auth/register', payload)
    saveSession(data)
    return data
  }

  const logout = async () => {
    try {
      await api.post('/auth/logout')
    } catch {
      // ignore network error during logout
    }
    localStorage.removeItem('athletiq_token')
    localStorage.removeItem('athletiq_user')
    setUser(null)
  }

  return (
    <AuthContext.Provider value={{ user, login, register, logout }}>
      {children}
    </AuthContext.Provider>
  )
}

export function useAuth() {
  const ctx = useContext(AuthContext)
  if (!ctx) throw new Error('useAuth must be used inside AuthProvider')
  return ctx
}
