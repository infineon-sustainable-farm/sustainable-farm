import { useState } from 'react'
import { ArrowLeft, KeyRound, MailCheck, ShieldCheck } from 'lucide-react'
import { Link, useSearchParams } from 'react-router-dom'
import { useTranslation } from 'react-i18next'
import { Button, Field, Input } from '../../shared/ui'
import AuthLayout from './AuthLayout'
import FormAlert from './FormAlert'
import PasswordFields from './PasswordFields'
import { passwordReady } from './authPaths'
import { authApi } from './authApi'
import { LOGIN_PATH } from './authPaths'
import { focusOnSurface, primaryLinkButton } from '../styles'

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
      <AuthLayout
        icon={done ? MailCheck : KeyRound}
        title={done ? t('auth.reset.requestSentTitle') : t('auth.reset.requestTitle')}
        subtitle={done ? null : t('auth.reset.requestSubtitle')}
      >
        {done ? (
          <FormAlert tone="success">{t('auth.reset.requestSent')}</FormAlert>
        ) : (
          <form onSubmit={(e) => { e.preventDefault(); run(() => authApi.requestPasswordReset(email)) }} className="flex flex-col gap-4" noValidate>
            <Field label={t('auth.fields.email')} required>
              <Input type="email" autoComplete="username" value={email} onChange={(e) => setEmail(e.target.value)} required autoFocus />
            </Field>
            <FormAlert>{error}</FormAlert>
            <Button type="submit" size="lg" loading={submitting} disabled={!email} fullWidth>{t('auth.reset.requestSubmit')}</Button>
          </form>
        )}
        <BackToLogin />
      </AuthLayout>
    )
  }

  const save = mode === 'invitation' ? authApi.acceptInvitation : authApi.confirmPasswordReset
  return (
    <AuthLayout icon={mode === 'invitation' ? ShieldCheck : KeyRound} title={t(`${keys}.title`)} subtitle={done ? null : t(`${keys}.subtitle`)}>
      {done ? (
        <div className="flex flex-col gap-4">
          <FormAlert tone="success">{t(`${keys}.done`)}</FormAlert>
          <Link to={LOGIN_PATH} className={`${primaryLinkButton} w-full`}>{t('auth.login.submit')}</Link>
        </div>
      ) : (
        <form onSubmit={(e) => { e.preventDefault(); run(() => save(token, password)) }} className="flex flex-col gap-4" noValidate>
          <PasswordFields password={password} confirmation={confirmation} onPassword={setPassword} onConfirmation={setConfirmation} />
          <FormAlert>{error}</FormAlert>
          <Button type="submit" size="lg" loading={submitting} disabled={!token || !passwordReady(password, confirmation)} fullWidth>
            {t(`${keys}.submit`)}
          </Button>
        </form>
      )}
      {!done && <BackToLogin />}
    </AuthLayout>
  )
}

function BackToLogin() {
  const { t } = useTranslation()
  return (
    <Link
      to={LOGIN_PATH}
      className={`mt-6 inline-flex items-center gap-2 rounded-control text-sm font-medium text-primary hover:underline ${focusOnSurface}`}
    >
      <ArrowLeft size={16} aria-hidden="true" />
      {t('auth.backToLogin')}
    </Link>
  )
}
