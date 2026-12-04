// Date arithmetic of the DateInput calendar, taken from the arc-design kit (stacks/react-ts/calendar.ts).
// Days are ISO strings (YYYY-MM-DD) held in UTC, so that no time zone shifts a day; the names of days and
// months and the first day of the week come from Intl, in the language of the page.

const ISO = /^(\d{4})-(\d{2})-(\d{2})$/

/** An ISO day as a UTC Date (midnight); undefined when the string is not a day that exists. */
export function fromIso(s) {
  const m = s ? ISO.exec(s) : null
  if (!m) return undefined
  const d = new Date(Date.UTC(+m[1], +m[2] - 1, +m[3]))
  return d.getUTCMonth() === +m[2] - 1 && d.getUTCDate() === +m[3] ? d : undefined
}

export const toIso = (d) => d.toISOString().slice(0, 10)

/** Today, local day, as ISO. */
export function todayIso() {
  const n = new Date()
  return toIso(new Date(Date.UTC(n.getFullYear(), n.getMonth(), n.getDate())))
}

export const addDays = (d, n) => new Date(d.getTime() + n * 86400000)

/** Same day n months later, brought back to the last day of the month when it does not exist. */
export function addMonths(d, n) {
  const y = d.getUTCFullYear()
  const m = d.getUTCMonth() + n
  const last = new Date(Date.UTC(y, m + 1, 0)).getUTCDate()
  return new Date(Date.UTC(y, m, Math.min(d.getUTCDate(), last)))
}

/** Brings an ISO day into [min, max]. */
export function clampIso(iso, min, max) {
  if (min && iso < min) return min
  if (max && iso > max) return max
  return iso
}

/** First day of the week, 0 (Sunday) to 6; Monday when the locale does not say (ISO 8601). */
export function weekStart(locale) {
  try {
    const l = new Intl.Locale(locale ?? new Intl.DateTimeFormat().resolvedOptions().locale)
    const first = (l.getWeekInfo?.() ?? l.weekInfo)?.firstDay
    return first ? first % 7 : 1
  } catch {
    return 1
  }
}

/** The weeks of the month of `d`, 7 cells each; a cell outside the month is null. */
export function monthWeeks(d, start) {
  const y = d.getUTCFullYear()
  const m = d.getUTCMonth()
  const first = new Date(Date.UTC(y, m, 1))
  const days = new Date(Date.UTC(y, m + 1, 0)).getUTCDate()
  const lead = (first.getUTCDay() - start + 7) % 7
  const cells = Array.from({ length: lead }, () => null)
  for (let i = 1; i <= days; i++) cells.push(new Date(Date.UTC(y, m, i)))
  while (cells.length % 7) cells.push(null)
  const weeks = []
  for (let i = 0; i < cells.length; i += 7) weeks.push(cells.slice(i, i + 7))
  return weeks
}

/** The 7 days of the week in display order: short name (header) and long name (abbr). */
export function weekdayNames(locale, start) {
  const short = new Intl.DateTimeFormat(locale, { weekday: 'short', timeZone: 'UTC' })
  const long = new Intl.DateTimeFormat(locale, { weekday: 'long', timeZone: 'UTC' })
  // 4 January 1970 is a Sunday
  return Array.from({ length: 7 }, (_, i) => {
    const d = new Date(Date.UTC(1970, 0, 4 + ((start + i) % 7)))
    return { short: short.format(d), long: long.format(d) }
  })
}

export const monthTitle = (d, locale) =>
  new Intl.DateTimeFormat(locale, { month: 'long', year: 'numeric', timeZone: 'UTC' }).format(d)

export const longDate = (d, locale) =>
  new Intl.DateTimeFormat(locale, {
    weekday: 'long',
    day: 'numeric',
    month: 'long',
    year: 'numeric',
    timeZone: 'UTC',
  }).format(d)
