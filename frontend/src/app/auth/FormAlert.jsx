/** The message of a sign-in form: an error, or a confirmation. */
export default function FormAlert({ tone = 'error', children }) {
  if (!children) return null
  const style = tone === 'error'
    ? 'border-error-fg bg-error-tint text-error-fg'
    : 'border-success-fg bg-success-bg text-success-fg'
  return (
    <p role={tone === 'error' ? 'alert' : 'status'} className={`rounded-tile border px-4 py-3 text-sm ${style}`}>
      {children}
    </p>
  )
}
