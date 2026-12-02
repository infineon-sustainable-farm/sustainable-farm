import { useTranslation } from 'react-i18next'
import LanguageSwitcher from '../LanguageSwitcher'

/** Full-screen frame of the sign-in pages: the logo, the name, one card, the language switch. */
export default function AuthLayout({ title, subtitle, children }) {
  const { t } = useTranslation()
  return (
    <div className="flex min-h-dvh flex-col bg-surface">
      <header className="flex items-center justify-between gap-4 px-4 py-4 sm:px-8">
        <div className="flex items-center gap-3">
          <img src="/logo.webp" alt="" width="40" height="40" className="size-10 rounded-tile" />
          <p className="font-semibold text-text">{t('appName')}</p>
        </div>
        <LanguageSwitcher tone="onSurface" className="w-36 shrink-0" />
      </header>
      <main className="flex flex-1 items-start justify-center px-4 pt-8 pb-16 sm:pt-16">
        <section className="w-full max-w-md rounded-card border border-border-subtle bg-surface-raised p-6 shadow-raised sm:p-8">
          <h1 className="text-2xl font-bold text-text">{title}</h1>
          {subtitle && <p className="mt-1 text-sm text-text-muted">{subtitle}</p>}
          <div className="mt-6">{children}</div>
        </section>
      </main>
    </div>
  )
}
