import { useState } from 'react'
import { Link, useSearchParams } from 'react-router-dom'
import { useTranslation } from 'react-i18next'
import { Button, Field, Input } from '../../shared/ui'
import AuthLayout from './AuthLayout'
import FormAlert from './FormAlert'
import PasswordFields from './PasswordFields'
import { passwordReady } from './authPaths'
import { authApi } from './authApi'

/**
 * The pages of a one-time link: accept an invitation (`mode="invitation"`), or reset a password
 * (`mode="reset"`). Without a token, the reset page asks for the email to send a link to.
 */
export default function SetPasswordPage({ mode }) {
  const { t } = useTranslation()
  const [params] = useSearchParams()
  const token = params.get('token')
  const [email, setEmail] = useState('')
  const [password, setPassword] = useState('')
  const [confirmation, setConfirmation] = useState('')
  const [error, setError] = useState(null)
  const [done, setDone] = useState(false)
  const [submitting, setSubmitting] = useState(false)
  const keys = `auth.${mode}`

  async function run(action) {
    setSubmitting(true)
    setError(null)
    try {
      await action()
      setDone(true)
    } catch (failure) {
      setError(failure.status === 400 ? failure.message : t('auth.unavailable'))
    } finally {
      setSubmitting(false)
    }
  }

  if (mode === 'reset' && !token) {
    return (
      <AuthLayout title={t('auth.reset.requestTitle')} subtitle={t('auth.reset.requestSubtitle')}>
        {done ? (
          <FormAlert tone="success">{t('auth.reset.requestSent')}</FormAlert>
        ) : (
          <form onSubmit={(e) => { e.preventDefault(); run(() => authApi.requestPasswordReset(email)) }} className="flex flex-col gap-4" noValidate>
            <Field label={t('auth.fields.email')} required>
              <Input type="email" autoComplete="username" value={email} onChange={(e) => setEmail(e.target.value)} required autoFocus />
            </Field>
            <FormAlert>{error}</FormAlert>
            <Button type="submit" loading={submitting} disabled={!email} fullWidth>{t('auth.reset.requestSubmit')}</Button>
          </form>
        )}
        <BackToLogin />
      </AuthLayout>
    )
  }

  const save = mode === 'invitation' ? authApi.acceptInvitation : authApi.confirmPasswordReset
  return (
    <AuthLayout title={t(`${keys}.title`)} subtitle={t(`${keys}.subtitle`)}>
      {done ? (
        <FormAlert tone="success">{t(`${keys}.done`)}</FormAlert>
      ) : (
        <form onSubmit={(e) => { e.preventDefault(); run(() => save(token, password)) }} className="flex flex-col gap-4" noValidate>
          <PasswordFields password={password} confirmation={confirmation} onPassword={setPassword} onConfirmation={setConfirmation} />
          <FormAlert>{error}</FormAlert>
          <Button type="submit" loading={submitting} disabled={!token || !passwordReady(password, confirmation)} fullWidth>
            {t(`${keys}.submit`)}
          </Button>
        </form>
      )}
      <BackToLogin />
    </AuthLayout>
  )
}

function BackToLogin() {
  const { t } = useTranslation()
  return (
    <Link to="/login" className="mt-4 block text-center text-sm font-medium text-primary hover:underline">
      {t('auth.backToLogin')}
    </Link>
  )
}
