import { useState, type FormEvent } from 'react'
import { Link, useLocation, useNavigate } from 'react-router-dom'
import { errorMessage } from '../api/auth'
import { useAuth } from '../auth/useAuth'
import AuthCard, { buttonClass, ErrorMessage, Field, inputClass } from '../components/AuthCard'
import { canAccessPath, homeForRole } from '../auth/roles'

export default function LoginPage() {
  const { logIn } = useAuth()
  const navigate = useNavigate()
  const location = useLocation()
  const requestedDestination = (location.state as { from?: string } | null)?.from
  const [email, setEmail] = useState('')
  const [password, setPassword] = useState('')
  const [error, setError] = useState<string | null>(null)
  const [submitting, setSubmitting] = useState(false)

  async function handleSubmit(event: FormEvent) {
    event.preventDefault()
    setError(null)
    setSubmitting(true)
    try {
      const account = await logIn(email, password)
      const destination = requestedDestination && canAccessPath(account, requestedDestination)
        ? requestedDestination
        : homeForRole(account)
      navigate(destination, { replace: true })
    } catch (err) {
      setError(errorMessage(err))
    } finally {
      setSubmitting(false)
    }
  }

  return (
    <AuthCard
      title="Log in"
      subtitle="Welcome back. Log in to start riding."
      footer={<>New to CoastLine? <Link to="/signup" className="font-semibold text-sky-700 hover:underline">Create an account</Link></>}
    >
      <form className="space-y-4" onSubmit={handleSubmit} noValidate>
        <Field label="Email">
          <input className={inputClass} type="email" autoComplete="email" required
            value={email} onChange={(e) => setEmail(e.target.value)} />
        </Field>
        <Field label="Password">
          <input className={inputClass} type="password" autoComplete="current-password" required
            value={password} onChange={(e) => setPassword(e.target.value)} />
        </Field>
        <ErrorMessage message={error} />
        <button className={buttonClass} type="submit" disabled={submitting || !email || !password}>
          {submitting ? 'Logging in…' : 'Log in'}
        </button>
      </form>
    </AuthCard>
  )
}
