import { useTranslation } from 'react-i18next'
import { HOME_PHOTO_SRC, HOME_PHOTO_SRCSET } from '../homePhoto'
import LanguageSwitcher from '../LanguageSwitcher'

/**
 * Frame of the sign-in pages (ADR 0005), in the look of the home page: from 1024 px, the orchard
 * photo under its scrim on the left with the name and the headline of the platform, the form on the
 * right; below, a band of the photo above the form, with the language switch in it.
 *
 * @param {{ title: string, subtitle?: string, icon?: import('react').ComponentType,
 *   footer?: import('react').ReactNode, children: import('react').ReactNode }} props
 *   `footer`: quiet text under the form (how to get an account, for example).
 */
export default function AuthLayout({ title, subtitle, icon: Icon, footer, children }) {
  const { t } = useTranslation()
  return (
    <div className="flex min-h-dvh flex-col bg-surface lg:flex-row">
      <aside className="relative isolate flex shrink-0 flex-col justify-between overflow-hidden text-on-scrim lg:w-[52%] xl:w-[56%]">
        <div data-grille-decor className="absolute inset-0 -z-10 bg-text after:absolute after:inset-0 after:bg-scrim">
          <img
            src={HOME_PHOTO_SRC}
            srcSet={HOME_PHOTO_SRCSET}
            sizes="(min-width: 64rem) 56vw, 100vw"
            width="1440"
            height="900"
            alt=""
            fetchPriority="high"
            decoding="async"
            className="size-full object-cover"
          />
        </div>
        <div className="flex items-center justify-between gap-3 px-6 py-5 sm:px-10 lg:py-8">
          <div className="flex min-w-0 items-center gap-3">
            <img src="/logo.webp" alt="" width="40" height="40" className="size-10 shrink-0 rounded-tile" />
            <p className="truncate font-semibold">{t('appName')}</p>
          </div>
          <LanguageSwitcher tone="onImage" className="w-36 shrink-0 lg:hidden" />
        </div>
        <div className="hidden max-w-xl flex-col gap-4 px-10 pb-14 lg:flex">
          <p className="text-sm font-semibold tracking-wider uppercase">{t('home.eyebrow')}</p>
          <p className="text-4xl font-bold tracking-tight text-balance xl:text-5xl">{t('home.hero')}</p>
          <p className="text-base opacity-90">{t('home.lede')}</p>
        </div>
      </aside>

      <main className="flex flex-1 flex-col px-6 py-5 sm:px-10 lg:py-8">
        <div className="hidden justify-end lg:flex">
          <LanguageSwitcher tone="onSurface" className="w-36 shrink-0" />
        </div>
        <div className="flex flex-1 items-start justify-center pt-8 pb-10 sm:pt-12 lg:items-center lg:pt-0">
          <section className="w-full max-w-sm">
            {Icon && (
              <span className="mb-5 flex size-12 items-center justify-center rounded-tile bg-primary-tint text-primary">
                <Icon size={24} aria-hidden="true" />
              </span>
            )}
            <h1 className="text-2xl font-bold tracking-tight text-text sm:text-3xl">{title}</h1>
            {subtitle && <p className="mt-2 text-sm text-text-muted">{subtitle}</p>}
            <div className="mt-8">{children}</div>
            {footer && <div className="mt-8 border-t border-border-subtle pt-5 text-sm text-text-muted">{footer}</div>}
          </section>
        </div>
      </main>
    </div>
  )
}
