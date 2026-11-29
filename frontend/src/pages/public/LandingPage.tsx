import React from 'react'
import { Link } from 'react-router-dom'
import { Activity, Bot, CheckCircle2, Dna, FlaskConical, ShieldCheck, Video } from 'lucide-react'

export default function LandingPage() {
  return (
    <div className="min-h-screen bg-slate-950 text-slate-100 flex flex-col">
      <header className="border-b border-slate-800/80 px-6 py-4 flex items-center justify-between max-w-7xl w-full mx-auto">
        <div className="flex items-center gap-2">
          <Activity className="w-6 h-6 text-cyan-400" />
          <span className="text-xl font-bold tracking-tight">ATHLETIQ AI</span>
          <span className="text-xs bg-cyan-500/15 text-cyan-300 px-2 py-0.5 rounded-full">v2.0</span>
        </div>
        <div className="flex items-center gap-3">
          <Link to="/login" className="btn-secondary">Sign In</Link>
          <Link to="/register" className="btn-primary">Create Account</Link>
        </div>
      </header>

      <main className="flex-1 max-w-7xl w-full mx-auto px-6 py-14 space-y-16">
        <section className="max-w-3xl space-y-5">
          <div className="inline-flex items-center gap-2 px-3 py-1 rounded-full bg-cyan-500/10 border border-cyan-500/30 text-cyan-300 text-xs font-medium">
            Your Personal AI Athletic Intelligence System
          </div>
          <h1 className="text-4xl md:text-5xl font-extrabold tracking-tight leading-tight">
            Analyze Your Movement. Understand Your Game. <span className="text-cyan-400">Engineer Your Improvement.</span>
          </h1>
          <p className="text-slate-300 text-lg">
            Transform cricket batting practice videos into evidence-linked pose measurements, longitudinal Movement DNA profiles, structured Technique Change Lab experiments, and coach-verified insights.
          </p>
          <div className="flex flex-wrap gap-3 pt-2">
            <Link to="/register" className="btn-primary px-6 py-3 text-base">Start Free Analysis</Link>
            <Link to="/login" className="btn-secondary px-6 py-3 text-base">Demo Sign In</Link>
          </div>
          <p className="text-xs text-slate-400">
            Cycle: RECORD → ANALYZE → UNDERSTAND → EXPERIMENT → PRACTICE → RE-MEASURE → VERIFY → GROW
          </p>
        </section>

        <section className="grid grid-cols-1 md:grid-cols-3 gap-5">
          <div className="card space-y-2">
            <Video className="w-6 h-6 text-cyan-400" />
            <h3 className="font-semibold text-base">Smart Camera & AI Replay</h3>
            <p className="text-sm text-slate-400">Pre-check lighting, framing, stability, and angle suitability before running frame-by-frame pose replay and confidence mapping.</p>
          </div>
          <div className="card space-y-2">
            <Dna className="w-6 h-6 text-cyan-400" />
            <h3 className="font-semibold text-base">ATHLETIQ Movement DNA</h3>
            <p className="text-sm text-slate-400">Track longitudinal joint-angle signatures, head stillness, stride repeatability, and Consistency Index across completed sessions.</p>
          </div>
          <div className="card space-y-2">
            <FlaskConical className="w-6 h-6 text-cyan-400" />
            <h3 className="font-semibold text-base">AI Technique Change Lab</h3>
            <p className="text-sm text-slate-400">Run structured practice experiments with verified drills, log repetitions, and compare comparable baseline vs follow-up recordings.</p>
          </div>
          <div className="card space-y-2">
            <CheckCircle2 className="w-6 h-6 text-emerald-400" />
            <h3 className="font-semibold text-base">Coach Verification Layer</h3>
            <p className="text-sm text-slate-400">Assigned coaches review AI observations separately as Confirmed, Needs Correction, or Additional Observation.</p>
          </div>
          <div className="card space-y-2">
            <Bot className="w-6 h-6 text-cyan-400" />
            <h3 className="font-semibold text-base">Grounded AI Companion</h3>
            <p className="text-sm text-slate-400">Ask questions backed strictly by your authorized session measurements and verified coaching rules—never fabricated scores.</p>
          </div>
          <div className="card space-y-2">
            <ShieldCheck className="w-6 h-6 text-cyan-400" />
            <h3 className="font-semibold text-base">Privacy & Scientific Rigor</h3>
            <p className="text-sm text-slate-400">Role-based access control, explicit video consent, full limitation disclosures, and zero medical or injury diagnostic claims.</p>
          </div>
        </section>
      </main>
    </div>
  )
}
