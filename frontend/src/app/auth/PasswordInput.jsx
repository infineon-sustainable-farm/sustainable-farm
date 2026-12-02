import { useState } from 'react'
import { Eye, EyeOff } from 'lucide-react'
import { useTranslation } from 'react-i18next'
import { IconButton, Input } from '../../shared/ui'

/**
 * A password field of the sign-in pages: the kit's Input with a button to show or hide what is
 * typed, and a warning when Caps Lock is on. Inside a Field, as an Input.
 */
export default function PasswordInput({ onKeyUp, ...props }) {
  const { t } = useTranslation()
  const [visible, setVisible] = useState(false)
  const [capsLock, setCapsLock] = useState(false)
  return (
    <div>
      <div className="relative">
        <Input
          {...props}
          type={visible ? 'text' : 'password'}
          className="pr-11"
          onKeyUp={(event) => {
            setCapsLock(event.getModifierState?.('CapsLock') ?? false)
            onKeyUp?.(event)
          }}
        />
        <span className="absolute inset-y-0 right-1 flex items-center">
          <IconButton
            icon={visible ? EyeOff : Eye}
            tone="neutral"
            label={visible ? t('auth.fields.hidePassword') : t('auth.fields.showPassword')}
            aria-pressed={visible}
            onClick={() => setVisible((shown) => !shown)}
          />
        </span>
      </div>
      {capsLock && <p className="mt-1 text-xs font-medium text-warning-fg" role="status">{t('auth.fields.capsLock')}</p>}
    </div>
  )
}
