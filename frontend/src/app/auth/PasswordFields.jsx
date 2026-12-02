import { useTranslation } from 'react-i18next'
import { Field } from '../../shared/ui'
import PasswordInput from './PasswordInput'
import { MIN_PASSWORD_LENGTH } from './authPaths'

/** A new password and its confirmation, with the rule shown under the first one. */
export default function PasswordFields({ password, confirmation, onPassword, onConfirmation }) {
  const { t } = useTranslation()
  const mismatch = confirmation.length > 0 && confirmation !== password
  return (
    <>
      <Field label={t('auth.fields.newPassword')} hint={t('auth.fields.passwordRule', { count: MIN_PASSWORD_LENGTH })} required>
        <PasswordInput autoComplete="new-password" value={password} onChange={(e) => onPassword(e.target.value)} required />
      </Field>
      <Field label={t('auth.fields.confirmPassword')} error={mismatch ? t('auth.fields.mismatch') : null} required>
        <PasswordInput autoComplete="new-password" value={confirmation} onChange={(e) => onConfirmation(e.target.value)} required />
      </Field>
    </>
  )
}

