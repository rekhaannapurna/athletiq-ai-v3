import React, { useEffect, useState } from 'react'
import { Bot, Send } from 'lucide-react'
import api from '../../api/client'

const SUGGESTED = [
  'What changed in my last three batting sessions?',
  'Why is my knee-angle variation high?',
  'Which measurement should I focus on?',
  'Suggest drills for my selected focus area.',
  'Did my latest practice experiment show a measurable change?',
]

export default function TrainingCompanionPage() {
  const [question, setQuestion] = useState('')
  const [history, setHistory] = useState<any[]>([])
  const [loading, setLoading] = useState(false)

  const load = () => {
    api.get('/companion/history').then((r) => setHistory(r.data)).catch(() => {})
  }
  useEffect(() => { load() }, [])

  const ask = async (q: string) => {
    if (!q.trim()) return
    setLoading(true)
    try {
      await api.post('/companion/ask', { question: q })
      setQuestion('')
      load()
    } finally {
      setLoading(false)
    }
  }

  return (
    <div className="space-y-6 max-w-4xl">
      <div>
        <h1 className="text-2xl font-bold flex items-center gap-2">
          <Bot className="w-6 h-6 text-cyan-400" /> Personal AI Training Companion
        </h1>
        <p className="text-sm text-slate-400">
          Answers strictly using your authorized stored sessions and verified coaching rules. Does not give medical or injury advice.
        </p>
      </div>

      <div className="flex flex-wrap gap-2">
        {SUGGESTED.map((s) => (
          <button key={s} onClick={() => ask(s)} className="btn-secondary text-xs">
            {s}
          </button>
        ))}
      </div>

      <form
        onSubmit={(e) => {
          e.preventDefault()
          ask(question)
        }}
        className="flex gap-2"
      >
        <input
          value={question}
          onChange={(e) => setQuestion(e.target.value)}
          placeholder="Ask about your sessions, metrics, drills, or experiments..."
          className="input-field"
        />
        <button type="submit" disabled={loading} className="btn-primary">
          <Send className="w-4 h-4" /> Ask
        </button>
      </form>

      <div className="space-y-3">
        {history.map((item) => (
          <div key={item.conversationId} className="card space-y-2">
            <div className="text-xs font-semibold text-cyan-400">You asked: {item.question}</div>
            <div className="text-sm text-slate-100 whitespace-pre-line">{item.answer}</div>
            <div className="flex flex-wrap gap-3 text-[11px] text-slate-400 pt-1 border-t border-slate-800">
              <span>Mode: {item.responseMode}</span>
              {Array.isArray(item.citations) && item.citations.length > 0 && (
                <span className="text-cyan-300">
                  Citations: {item.citations.map((c: any) => JSON.stringify(c)).join(' ')}
                </span>
              )}
            </div>
          </div>
        ))}
      </div>
    </div>
  )
}
