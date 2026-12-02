import { useState } from 'react'
import { KeyRound } from 'lucide-react'
import { Link, useNavigate } from 'react-router-dom'
import { useTranslation } from 'react-i18next'
import { Button, Field, useToast } from '../../shared/ui'
import AuthLayout from './AuthLayout'
import FormAlert from './FormAlert'
import PasswordFields from './PasswordFields'
import PasswordInput from './PasswordInput'
import { focusOnSurface } from '../styles'
import { passwordReady } from './authPaths'
import { authApi } from './authApi'
import { useAuth } from './useAuth'

/** Change of the password of the signed-in user; required after a temporary password. */
export default function ChangePasswordPage() {
  const { t } = useTranslation()
  const { user, refreshUser } = useAuth()
  const navigate = useNavigate()
  const toast = useToast()
  const [current, setCurrent] = useState('')
  const [password, setPassword] = useState('')
  const [confirmation, setConfirmation] = useState('')
  const [error, setError] = useState(null)
  const [submitting, setSubmitting] = useState(false)
  const required = Boolean(user?.mustChangePassword)

  async function submit(event) {
    event.preventDefault()
    setSubmitting(true)
    setError(null)
    try {
      await authApi.changePassword(current, password)
      await refreshUser()
      toast.success(t('auth.change.done'))
      navigate('/', { replace: true })
    } catch (failure) {
      setError(failure.status === 400 ? failure.message : t('auth.unavailable'))
      setSubmitting(false)
    }
  }

  return (
    <AuthLayout icon={KeyRound} title={t('auth.change.title')} subtitle={required ? t('auth.change.required') : t('auth.change.subtitle')}>
      <form onSubmit={submit} className="flex flex-col gap-4" noValidate>
        <Field label={t('auth.fields.currentPassword')} required>
          <PasswordInput autoComplete="current-password" value={current} onChange={(e) => setCurrent(e.target.value)} required autoFocus />
        </Field>
        <PasswordFields password={password} confirmation={confirmation} onPassword={setPassword} onConfirmation={setConfirmation} />
        <FormAlert>{error}</FormAlert>
        <Button type="submit" size="lg" loading={submitting} disabled={!current || !passwordReady(password, confirmation)} fullWidth>
          {t('auth.change.submit')}
        </Button>
        {!required && (
          <Link to="/" className={`self-center rounded-control text-sm font-medium text-primary hover:underline ${focusOnSurface}`}>{t('auth.cancel')}</Link>
        )}
      </form>
    </AuthLayout>
  )
}
