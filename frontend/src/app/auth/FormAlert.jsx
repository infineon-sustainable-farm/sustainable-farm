const TONES = {
  error: 'border-error-fg bg-error-tint text-error-fg',
  success: 'border-success-fg bg-success-bg text-success-fg',
  warning: 'border-warning-fg bg-warning-tint text-warning-fg',
}

/** The message of a sign-in form: an error, a confirmation, or a warning (session expired). */
export default function FormAlert({ tone = 'error', children }) {
  if (!children) return null
  const style = TONES[tone] ?? TONES.error
  return (
    <p role={tone === 'error' ? 'alert' : 'status'} className={`rounded-tile border px-4 py-3 text-sm ${style}`}>
      {children}
    </p>
  )
}
