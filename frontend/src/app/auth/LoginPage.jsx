import { useState } from 'react'
import { Link, Navigate, useLocation } from 'react-router-dom'
import { useTranslation } from 'react-i18next'
import { Button, Field, Input } from '../../shared/ui'
import AuthLayout from './AuthLayout'
import FormAlert from './FormAlert'
import { nextPath } from './authPaths'
import { useAuth } from './useAuth'

/** Sign-in with the email of the Staff directory and the password. */
export default function LoginPage() {
  const { t } = useTranslation()
  const { enabled, user, loading, signIn } = useAuth()
  const location = useLocation()
  const [email, setEmail] = useState('')
  const [password, setPassword] = useState('')
  const [error, setError] = useState(null)
  const [submitting, setSubmitting] = useState(false)

  if (loading) return null
  if (!enabled || user) return <Navigate to={nextPath(location.search)} replace />

  async function submit(event) {
    event.preventDefault()
    setSubmitting(true)
    setError(null)
    try {
      await signIn(email, password)
      // The render below then sends to the page asked before signing in.
    } catch (failure) {
      setError(failure.status === 401 ? t('auth.login.refused') : t('auth.unavailable'))
      setSubmitting(false)
    }
  }

  return (
    <AuthLayout title={t('auth.login.title')} subtitle={t('auth.login.subtitle')}>
      <form onSubmit={submit} className="flex flex-col gap-4" noValidate>
        <Field label={t('auth.fields.email')} required>
          <Input type="email" autoComplete="username" value={email} onChange={(e) => setEmail(e.target.value)} required autoFocus />
        </Field>
        <Field label={t('auth.fields.password')} required>
          <Input type="password" autoComplete="current-password" value={password} onChange={(e) => setPassword(e.target.value)} required />
        </Field>
        <FormAlert>{error}</FormAlert>
        <Button type="submit" loading={submitting} disabled={!email || !password} fullWidth>
          {t('auth.login.submit')}
        </Button>
        <Link to="/reset-password" className="text-center text-sm font-medium text-primary hover:underline">
          {t('auth.login.forgot')}
        </Link>
      </form>
    </AuthLayout>
  )
}
