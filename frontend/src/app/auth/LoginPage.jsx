import { useState } from 'react'
import { LogIn } from 'lucide-react'
import { Link, Navigate, useLocation } from 'react-router-dom'
import { useTranslation } from 'react-i18next'
import { Button, Field, Input } from '../../shared/ui'
import AuthLayout from './AuthLayout'
import FormAlert from './FormAlert'
import PasswordInput from './PasswordInput'
import { focusOnSurface } from '../styles'
import { nextPath } from './authPaths'
import { consumeSessionExpired } from './sessionExpiry'
import { useAuth } from './useAuth'

/**
 * Sign-in with the email of the Staff directory and the password. There is no sign-up: an account
 * comes from an invitation of a platform admin (ADR 0005), which the footer says.
 */
export default function LoginPage() {
  const { t } = useTranslation()
  const { enabled, user, loading, signIn } = useAuth()
  const location = useLocation()
  const [email, setEmail] = useState('')
  const [password, setPassword] = useState('')
  const [error, setError] = useState(null)
  const [submitting, setSubmitting] = useState(false)
  // Read once: the notice stays while the page is open, and is gone at the next visit.
  const [expired] = useState(consumeSessionExpired)

  if (loading) return null
  if (!enabled || user) return <Navigate to={nextPath(location.search, user)} replace />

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
    <AuthLayout icon={LogIn} title={t('auth.login.title')} subtitle={t('auth.login.subtitle')} footer={<NoAccount />}>
      <form onSubmit={submit} className="flex flex-col gap-4" noValidate>
        {expired && !error && <FormAlert tone="warning">{t('auth.login.sessionExpired')}</FormAlert>}
        <Field label={t('auth.fields.email')} required>
          <Input type="email" autoComplete="username" value={email} onChange={(e) => setEmail(e.target.value)} required autoFocus />
        </Field>
        <div className="flex flex-col gap-2">
          <Field label={t('auth.fields.password')} required>
            <PasswordInput autoComplete="current-password" value={password} onChange={(e) => setPassword(e.target.value)} required />
          </Field>
          <Link to="/reset-password" className={`self-end rounded-control text-sm font-medium text-primary hover:underline ${focusOnSurface}`}>
            {t('auth.login.forgot')}
          </Link>
        </div>
        <FormAlert>{error}</FormAlert>
        <Button type="submit" size="lg" loading={submitting} disabled={!email || !password} fullWidth>
          {t('auth.login.submit')}
        </Button>
      </form>
    </AuthLayout>
  )
}

/** How to get an account: there is no sign-up, an admin invites. */
function NoAccount() {
  const { t } = useTranslation()
  return (
    <>
      <p className="font-medium text-text">{t('auth.login.noAccountTitle')}</p>
      <p className="mt-1">{t('auth.login.noAccount')}</p>
    </>
  )
}
