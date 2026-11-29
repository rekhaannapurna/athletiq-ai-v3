import React, { useEffect, useState } from 'react'
import { NavLink, Outlet, useNavigate } from 'react-router-dom'
import {
  Activity, Bell, Bot, CalendarCheck, CheckCircle2, ClipboardCheck,
  Dna, FileText, FlaskConical, HeartPulse, History, LayoutDashboard, LogOut,
  Menu, Monitor, Settings, ShieldCheck, Sliders, Upload, UserCircle, Users, X
} from 'lucide-react'
import { useAuth } from '../context/AuthContext'
import api from '../api/client'

interface NavItem {
  to: string
  label: string
  icon: React.ReactNode
}

const ATHLETE_NAV: NavItem[] = [
  { to: '/athlete/overview', label: 'Overview', icon: <LayoutDashboard className="w-4 h-4" /> },
  { to: '/athlete/new-analysis', label: 'New Analysis', icon: <Upload className="w-4 h-4" /> },
  { to: '/athlete/history', label: 'Analysis History', icon: <History className="w-4 h-4" /> },
  { to: '/athlete/movement-dna', label: 'Movement DNA', icon: <Dna className="w-4 h-4" /> },
  { to: '/athlete/change-lab', label: 'Technique Change Lab', icon: <FlaskConical className="w-4 h-4" /> },
  { to: '/athlete/companion', label: 'AI Training Companion', icon: <Bot className="w-4 h-4" /> },
  { to: '/athlete/practice-planner', label: 'Practice Planner', icon: <CalendarCheck className="w-4 h-4" /> },
  { to: '/athlete/recovery', label: 'Recovery & Load', icon: <HeartPulse className="w-4 h-4" /> },
  { to: '/athlete/timeline', label: 'Growth Timeline', icon: <Activity className="w-4 h-4" /> },
  { to: '/athlete/reports', label: 'Reports', icon: <FileText className="w-4 h-4" /> },
  { to: '/athlete/profile', label: 'Profile', icon: <UserCircle className="w-4 h-4" /> },
]

const COACH_NAV: NavItem[] = [
  { to: '/coach/overview', label: 'Overview', icon: <LayoutDashboard className="w-4 h-4" /> },
  { to: '/coach/athletes', label: 'My Athletes', icon: <Users className="w-4 h-4" /> },
  { to: '/coach/analysis', label: 'Athlete Analysis', icon: <History className="w-4 h-4" /> },
  { to: '/coach/movement-dna', label: 'Movement DNA', icon: <Dna className="w-4 h-4" /> },
  { to: '/coach/experiments', label: 'Practice Experiments', icon: <FlaskConical className="w-4 h-4" /> },
  { to: '/coach/verification', label: 'AI Verification', icon: <CheckCircle2 className="w-4 h-4" /> },
  { to: '/coach/recovery', label: 'Recovery & Strain', icon: <HeartPulse className="w-4 h-4" /> },
  { to: '/coach/feedback', label: 'Feedback', icon: <ClipboardCheck className="w-4 h-4" /> },
  { to: '/coach/reports', label: 'Reports', icon: <FileText className="w-4 h-4" /> },
]

const ADMIN_NAV: NavItem[] = [
  { to: '/admin/overview', label: 'Overview', icon: <LayoutDashboard className="w-4 h-4" /> },
  { to: '/admin/users', label: 'User Management', icon: <Users className="w-4 h-4" /> },
  { to: '/admin/assignments', label: 'Coach Assignments', icon: <ShieldCheck className="w-4 h-4" /> },
  { to: '/admin/sports', label: 'Sports & Activities', icon: <Settings className="w-4 h-4" /> },
  { to: '/admin/ai-processing', label: 'AI Processing', icon: <Activity className="w-4 h-4" /> },
  { to: '/admin/rules', label: 'Evaluation Rules', icon: <Sliders className="w-4 h-4" /> },
  { to: '/admin/monitoring', label: 'System Monitoring', icon: <Monitor className="w-4 h-4" /> },
]

export default function AppShell() {
  const { user, logout } = useAuth()
  const navigate = useNavigate()
  const [sidebarOpen, setSidebarOpen] = useState(false)
  const [notifOpen, setNotifOpen] = useState(false)
  const [notifications, setNotifications] = useState<any[]>([])

  const navItems =
    user?.role === 'COACH' ? COACH_NAV : user?.role === 'ADMIN' ? ADMIN_NAV : ATHLETE_NAV

  useEffect(() => {
    api.get('/notifications').then((r) => setNotifications(r.data)).catch(() => {})
  }, [])

  const unread = notifications.filter((n) => !n.isRead).length

  const markRead = async (id: number) => {
    await api.post(`/notifications/${id}/read`)
    setNotifications((prev) => prev.map((n) => (n.notificationId === id ? { ...n, isRead: true } : n)))
  }

  return (
    <div className="min-h-screen flex bg-slate-950 text-slate-100">
      {/* Sidebar */}
      <aside
        className={`fixed inset-y-0 left-0 z-40 w-64 bg-slate-900 border-r border-slate-800 transform transition-transform md:static md:translate-x-0 ${
          sidebarOpen ? 'translate-x-0' : '-translate-x-full'
        }`}
      >
        <div className="h-16 flex items-center justify-between px-5 border-b border-slate-800">
          <div>
            <span className="text-lg font-bold tracking-tight text-cyan-400">ATHLETIQ AI</span>
            <span className="ml-2 text-[10px] uppercase bg-cyan-500/15 text-cyan-300 px-1.5 py-0.5 rounded">
              v2.0
            </span>
          </div>
          <button className="md:hidden text-slate-400" onClick={() => setSidebarOpen(false)}>
            <X className="w-5 h-5" />
          </button>
        </div>

        <div className="px-4 py-3 border-b border-slate-800/70">
          <div className="text-xs font-semibold text-slate-400 uppercase">{user?.role}</div>
          <div className="text-sm font-medium truncate">{user?.fullName}</div>
        </div>

        <nav className="p-3 space-y-1 overflow-y-auto max-h-[calc(100vh-9rem)]">
          {navItems.map((item) => (
            <NavLink
              key={item.to}
              to={item.to}
              onClick={() => setSidebarOpen(false)}
              className={({ isActive }) =>
                `flex items-center gap-3 px-3 py-2 rounded-lg text-sm font-medium transition ${
                  isActive
                    ? 'bg-cyan-500/15 text-cyan-300 border border-cyan-500/30'
                    : 'text-slate-300 hover:bg-slate-800/70'
                }`
              }
            >
              {item.icon}
              <span>{item.label}</span>
            </NavLink>
          ))}
        </nav>
      </aside>

      {/* Main content */}
      <div className="flex-1 flex flex-col min-w-0">
        <header className="h-16 bg-slate-900/60 border-b border-slate-800 px-4 md:px-6 flex items-center justify-between">
          <div className="flex items-center gap-3">
            <button className="md:hidden text-slate-300" onClick={() => setSidebarOpen(true)}>
              <Menu className="w-5 h-5" />
            </button>
            <span className="text-xs text-slate-400 hidden sm:inline">
              Analyze Your Movement. Understand Your Game. Engineer Your Improvement.
            </span>
          </div>

          <div className="flex items-center gap-3 relative">
            <button
              onClick={() => setNotifOpen((v) => !v)}
              className="relative p-2 rounded-lg bg-slate-800 hover:bg-slate-700 text-slate-200"
              title="Notifications"
            >
              <Bell className="w-4 h-4" />
              {unread > 0 && (
                <span className="absolute -top-1 -right-1 w-4 h-4 text-[10px] rounded-full bg-cyan-500 text-slate-950 font-bold flex items-center justify-center">
                  {unread}
                </span>
              )}
            </button>

            {notifOpen && (
              <div className="absolute right-0 top-12 w-80 bg-slate-900 border border-slate-700 rounded-xl shadow-xl p-3 z-50 max-h-80 overflow-y-auto">
                <div className="text-xs font-semibold text-slate-400 mb-2">Notifications</div>
                {notifications.length === 0 ? (
                  <p className="text-xs text-slate-500">No notifications yet.</p>
                ) : (
                  <div className="space-y-2">
                    {notifications.slice(0, 8).map((n) => (
                      <div
                        key={n.notificationId}
                        onClick={() => markRead(n.notificationId)}
                        className={`p-2 rounded-lg text-xs cursor-pointer border ${
                          n.isRead ? 'bg-slate-950/50 border-slate-800 text-slate-400' : 'bg-cyan-950/30 border-cyan-800/50 text-slate-100'
                        }`}
                      >
                        <div className="font-semibold">{n.title}</div>
                        <div className="mt-0.5">{n.message}</div>
                      </div>
                    ))}
                  </div>
                )}
              </div>
            )}

            <button
              onClick={async () => {
                await logout()
                navigate('/login')
              }}
              className="btn-secondary text-xs px-3 py-1.5"
            >
              <LogOut className="w-3.5 h-3.5" />
              <span>Logout</span>
            </button>
          </div>
        </header>

        <main className="flex-1 p-4 md:p-6 max-w-7xl w-full mx-auto">
          <Outlet />
        </main>
      </div>
    </div>
  )
}
