import { useState, type FormEvent } from 'react'
import { Link, useNavigate } from 'react-router-dom'
import { errorMessage, signUp } from '../api/auth'
import { useAuth } from '../auth/useAuth'
import AuthCard, { buttonClass, ErrorMessage, Field, inputClass } from '../components/AuthCard'

const MIN_PASSWORD = 8

/** Today as YYYY-MM-DD in the browser's time zone, for the date picker's upper limit. */
function today(): string {
  const now = new Date()
  return new Date(now.getTime() - now.getTimezoneOffset() * 60_000).toISOString().slice(0, 10)
}

export default function SignUpPage() {
  const { logIn } = useAuth()
  const navigate = useNavigate()
  const [email, setEmail] = useState('')
  const [password, setPassword] = useState('')
  const [birthDate, setBirthDate] = useState('')
  const [error, setError] = useState<string | null>(null)
  const [submitting, setSubmitting] = useState(false)

  const canSubmit = email !== '' && password.length >= MIN_PASSWORD && birthDate !== '' && !submitting

  async function handleSubmit(event: FormEvent) {
    event.preventDefault()
    setError(null)
    setSubmitting(true)
    try {
      await signUp({ email, password, birthDate })
      // The account exists: log straight in so the tourist can start riding.
      await logIn(email, password)
      navigate('/rides', { replace: true })
    } catch (err) {
      setError(errorMessage(err))
    } finally {
      setSubmitting(false)
    }
  }

  return (
    <AuthCard
      title="Create your account"
      subtitle="Sign up with your email to start riding. You must be 16 or older."
      footer={<>Already have an account? <Link to="/login" className="font-semibold text-sky-700 hover:underline">Log in</Link></>}
    >
      <form className="space-y-4" onSubmit={handleSubmit} noValidate>
        <Field label="Email">
          <input className={inputClass} type="email" autoComplete="email" required
            value={email} onChange={(e) => setEmail(e.target.value)} />
        </Field>
        <Field label="Password" hint={`At least ${MIN_PASSWORD} characters.`}>
          <input className={inputClass} type="password" autoComplete="new-password" required minLength={MIN_PASSWORD} maxLength={72}
            value={password} onChange={(e) => setPassword(e.target.value)} />
        </Field>
        <Field label="Date of birth">
          <input className={inputClass} type="date" required max={today()}
            value={birthDate} onChange={(e) => setBirthDate(e.target.value)} />
        </Field>
        <ErrorMessage message={error} />
        <button className={buttonClass} type="submit" disabled={!canSubmit}>
          {submitting ? 'Creating account…' : 'Sign up'}
        </button>
      </form>
    </AuthCard>
  )
}
