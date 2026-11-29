import React from 'react'
import { BrowserRouter, Navigate, Route, Routes } from 'react-router-dom'
import { AuthProvider, useAuth } from './context/AuthContext'
import AppShell from './components/AppShell'
import LandingPage from './pages/public/LandingPage'
import LoginPage from './pages/public/LoginPage'
import RegisterPage from './pages/public/RegisterPage'
import AthleteOverview from './pages/athlete/AthleteOverview'
import NewAnalysisPage from './pages/athlete/NewAnalysisPage'
import AnalysisHistoryPage from './pages/athlete/AnalysisHistoryPage'
import AnalysisDetailPage from './pages/athlete/AnalysisDetailPage'
import MovementDnaPage from './pages/athlete/MovementDnaPage'
import TechniqueChangeLabPage from './pages/athlete/TechniqueChangeLabPage'
import TrainingCompanionPage from './pages/athlete/TrainingCompanionPage'
import PracticePlannerPage from './pages/athlete/PracticePlannerPage'
import GrowthTimelinePage from './pages/athlete/GrowthTimelinePage'
import RecoveryGuidancePage from './pages/athlete/RecoveryGuidancePage'
import ReportsPage from './pages/athlete/ReportsPage'
import ProfilePage from './pages/athlete/ProfilePage'
import CoachWorkspace from './pages/coach/CoachWorkspace'
import AdminWorkspace from './pages/admin/AdminWorkspace'

function RequireRole({ roles, children }: { roles: string[]; children: React.ReactNode }) {
  const { user } = useAuth()
  if (!user) return <Navigate to="/login" replace />
  if (!roles.includes(user.role)) return <Navigate to="/" replace />
  return <>{children}</>
}

export default function App() {
  return (
    <AuthProvider>
      <BrowserRouter>
        <Routes>
          <Route path="/" element={<LandingPage />} />
          <Route path="/login" element={<LoginPage />} />
          <Route path="/register" element={<RegisterPage />} />

          {/* Athlete Routes */}
          <Route path="/athlete" element={<RequireRole roles={['ATHLETE']}><AppShell /></RequireRole>}>
            <Route path="overview" element={<AthleteOverview />} />
            <Route path="new-analysis" element={<NewAnalysisPage />} />
            <Route path="history" element={<AnalysisHistoryPage />} />
            <Route path="analysis/:analysisId" element={<AnalysisDetailPage />} />
            <Route path="movement-dna" element={<MovementDnaPage />} />
            <Route path="change-lab" element={<TechniqueChangeLabPage />} />
            <Route path="companion" element={<TrainingCompanionPage />} />
            <Route path="practice-planner" element={<PracticePlannerPage />} />
            <Route path="recovery" element={<RecoveryGuidancePage />} />
            <Route path="timeline" element={<GrowthTimelinePage />} />
            <Route path="reports" element={<ReportsPage />} />
            <Route path="profile" element={<ProfilePage />} />
          </Route>

          {/* Coach Routes */}
          <Route path="/coach" element={<RequireRole roles={['COACH']}><AppShell /></RequireRole>}>
            <Route path="overview" element={<CoachWorkspace section="overview" />} />
            <Route path="athletes" element={<CoachWorkspace section="athletes" />} />
            <Route path="analysis" element={<CoachWorkspace section="analysis" />} />
            <Route path="movement-dna" element={<CoachWorkspace section="movement-dna" />} />
            <Route path="experiments" element={<CoachWorkspace section="experiments" />} />
            <Route path="verification" element={<CoachWorkspace section="verification" />} />
            <Route path="recovery" element={<CoachWorkspace section="recovery" />} />
            <Route path="feedback" element={<CoachWorkspace section="feedback" />} />
            <Route path="reports" element={<CoachWorkspace section="reports" />} />
          </Route>

          {/* Admin Routes */}
          <Route path="/admin" element={<RequireRole roles={['ADMIN']}><AppShell /></RequireRole>}>
            <Route path="overview" element={<AdminWorkspace section="overview" />} />
            <Route path="users" element={<AdminWorkspace section="users" />} />
            <Route path="assignments" element={<AdminWorkspace section="assignments" />} />
            <Route path="sports" element={<AdminWorkspace section="sports" />} />
            <Route path="ai-processing" element={<AdminWorkspace section="ai-processing" />} />
            <Route path="rules" element={<AdminWorkspace section="rules" />} />
            <Route path="monitoring" element={<AdminWorkspace section="monitoring" />} />
          </Route>

          <Route path="*" element={<Navigate to="/" replace />} />
        </Routes>
      </BrowserRouter>
    </AuthProvider>
  )
}
