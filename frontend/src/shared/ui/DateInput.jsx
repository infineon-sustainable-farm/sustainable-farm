import { forwardRef, useCallback, useEffect, useId, useLayoutEffect, useRef, useState } from 'react'
import { CalendarDays, ChevronLeft, ChevronRight } from 'lucide-react'
import { useTranslation } from 'react-i18next'
import Button from './Button'
import IconButton from './IconButton'
import { cx } from './cx'
import { controlBase, transition } from './styles'
import {
  addDays,
  addMonths,
  clampIso,
  fromIso,
  longDate,
  monthTitle,
  monthWeeks,
  todayIso,
  toIso,
  weekStart,
  weekdayNames,
} from './calendar'

const GAP = 4
const MARGIN = 8

/** Browsers with the popover API put the calendar in the top layer; others show it fixed. */
const SUPPORTS_POPOVER = typeof HTMLElement !== 'undefined' && 'showPopover' in HTMLElement.prototype

/**
 * Sets the value of the native field as a user would, so that React (onChange) and plain forms both
 * see the change.
 */
function setNativeValue(input, value) {
  const setter = Object.getOwnPropertyDescriptor(HTMLInputElement.prototype, 'value').set
  setter.call(input, value)
  input.dispatchEvent(new Event('input', { bubbles: true }))
}

/**
 * Date field of the kit: the native date field, where the date is typed, and the calendar of the
 * application in place of the browser one (whose look and buttons change from one browser to
 * another, and which follows the dark theme of the system). The calendar, after the "Date Picker
 * Dialog" of the WAI-ARIA APG as the DatePicker of arc-design: a grid moved with the arrows, Home,
 * End, Page Up / Down (Shift for the year), Enter or Space picks, Escape closes; "Today" and "Clear"
 * below. It opens in the top layer (popover), so no dialog or card cuts it.
 *
 * Used by Input for type="date": same props as a native date field (value, onChange, min, max…).
 */
const DateInput = forwardRef(function DateInput({ className, disabled, min, max, onKeyDown, ...props }, ref) {
  const { t, i18n } = useTranslation('common')
  const locale = i18n.resolvedLanguage || i18n.language || undefined
  const uid = useId()
  const wrapperRef = useRef(null)
  const inputRef = useRef(null)
  const buttonRef = useRef(null)
  const panelRef = useRef(null)
  const [open, setOpen] = useState(false)
  const [focus, setFocus] = useState('')
  const [today, setToday] = useState('')
  const [position, setPosition] = useState(null)

  const setRefs = useCallback(
    (node) => {
      inputRef.current = node
      if (typeof ref === 'function') ref(node)
      else if (ref) ref.current = node
    },
    [ref],
  )

  const value = props.value ?? inputRef.current?.value ?? ''
  const selected = fromIso(value)
  const start = weekStart(locale)
  const shown = fromIso(focus) ?? fromIso(today) ?? new Date()
  const weeks = monthWeeks(shown, start)
  const names = weekdayNames(locale, start)
  const outOfRange = (iso) => (!!min && iso < min) || (!!max && iso > max)

  function show() {
    const now = todayIso()
    setToday(now)
    setFocus(clampIso(inputRef.current?.value || now, min, max))
    setPosition(null)
    setOpen(true)
  }

  function close(returnFocus) {
    setOpen(false)
    if (returnFocus) buttonRef.current?.focus()
  }

  function commit(iso) {
    if (inputRef.current) setNativeValue(inputRef.current, iso)
    close(true)
  }

  function pick(iso) {
    if (!outOfRange(iso)) commit(iso)
  }

  const place = useCallback(() => {
    const wrapper = wrapperRef.current
    const panel = panelRef.current
    if (!wrapper || !panel) return
    const field = wrapper.getBoundingClientRect()
    const height = panel.offsetHeight
    const width = panel.offsetWidth
    // Under the field; above when it only fits there; else on the side with the most room.
    const below = window.innerHeight - field.bottom - GAP - MARGIN
    const above = field.top - GAP - MARGIN
    const under = height <= below || (height > above && below >= above)
    const top = under
      ? Math.min(field.bottom + GAP, Math.max(MARGIN, window.innerHeight - MARGIN - height))
      : Math.max(MARGIN, field.top - GAP - height)
    const left = Math.max(MARGIN, Math.min(field.left, window.innerWidth - width - MARGIN))
    setPosition({ top, left })
  }, [])

  // Opens in the top layer, then places the calendar under the field (above when there is no room).
  useLayoutEffect(() => {
    if (!open) return undefined
    const panel = panelRef.current
    if (panel?.showPopover && !panel.matches(':popover-open')) panel.showPopover()
    place()
    window.addEventListener('resize', place)
    window.addEventListener('scroll', place, true)
    return () => {
      window.removeEventListener('resize', place)
      window.removeEventListener('scroll', place, true)
    }
  }, [open, place])

  // The active day takes the focus once the calendar is placed (hidden before), and on every move.
  const placed = position !== null
  useEffect(() => {
    if (open && placed) panelRef.current?.querySelector('td[tabindex="0"]')?.focus({ preventScroll: true })
  }, [open, placed, focus])

  // A click outside the field and the calendar closes it.
  useEffect(() => {
    if (!open) return undefined
    const outside = (event) => {
      if (!wrapperRef.current?.contains(event.target)) setOpen(false)
    }
    document.addEventListener('pointerdown', outside, true)
    return () => document.removeEventListener('pointerdown', outside, true)
  }, [open])

  function moveTo(date) {
    setFocus(clampIso(toIso(date), min, max))
  }

  function gridKeyDown(event) {
    const day = fromIso(focus)
    if (!day) return
    const pos = (day.getUTCDay() - start + 7) % 7
    let next
    if (event.key === 'ArrowRight') next = addDays(day, 1)
    else if (event.key === 'ArrowLeft') next = addDays(day, -1)
    else if (event.key === 'ArrowDown') next = addDays(day, 7)
    else if (event.key === 'ArrowUp') next = addDays(day, -7)
    else if (event.key === 'Home') next = addDays(day, -pos)
    else if (event.key === 'End') next = addDays(day, 6 - pos)
    else if (event.key === 'PageUp') next = addMonths(day, event.shiftKey ? -12 : -1)
    else if (event.key === 'PageDown') next = addMonths(day, event.shiftKey ? 12 : 1)
    else if (event.key === 'Enter' || event.key === ' ') {
      event.preventDefault()
      pick(focus)
      return
    } else return
    event.preventDefault()
    moveTo(next)
  }

  // Escape closes (and not the dialog around the field); Tab cycles inside the calendar.
  function panelKeyDown(event) {
    if (event.key === 'Escape') {
      event.preventDefault()
      event.stopPropagation()
      close(true)
    } else if (event.key === 'Tab' && panelRef.current) {
      const items = [...panelRef.current.querySelectorAll('button:not(:disabled), td[tabindex="0"]')]
      const index = items.indexOf(document.activeElement)
      event.preventDefault()
      event.stopPropagation()
      items[(index + (event.shiftKey ? -1 : 1) + items.length) % items.length]?.focus()
    }
  }

  const openLabel = selected ? `${t('datePicker.open')}, ${longDate(selected, locale)}` : t('datePicker.open')
  const todayAllowed = !today || !outOfRange(today)

  return (
    <div ref={wrapperRef} className={cx('relative', className)}>
      <input
        ref={setRefs}
        type="date"
        min={min}
        max={max}
        disabled={disabled}
        className={cx(controlBase, 'min-w-0 [&::-webkit-calendar-picker-indicator]:hidden')}
        onKeyDown={(event) => {
          // Alt + Down opens the calendar of the application, not the browser one.
          if (event.key === 'ArrowDown' && event.altKey) {
            event.preventDefault()
            show()
          }
          onKeyDown?.(event)
        }}
        {...props}
      />
      <IconButton
        ref={buttonRef}
        icon={CalendarDays}
        label={openLabel}
        tone="neutral"
        disabled={disabled}
        aria-haspopup="dialog"
        aria-expanded={open}
        className="absolute right-1 top-1/2 -translate-y-1/2 bg-surface-raised"
        onClick={() => (open ? close(false) : show())}
      />
      {open && (
        <div
          ref={panelRef}
          popover={SUPPORTS_POPOVER ? 'manual' : undefined}
          role="dialog"
          aria-modal="true"
          aria-label={t('datePicker.open')}
          tabIndex={-1}
          onKeyDown={panelKeyDown}
          style={position ? { top: position.top, left: position.left } : { visibility: 'hidden' }}
          className={cx(
            'fixed inset-auto z-(--z-toast) m-0 w-72 overflow-visible rounded-tile border border-border-subtle',
            'bg-surface-raised p-3 text-text shadow-overlay',
          )}
        >
          <div className="mb-2 flex items-center justify-between gap-2">
            <IconButton
              icon={ChevronLeft}
              label={t('datePicker.previous')}
              tone="neutral"
              onClick={() => moveTo(addMonths(shown, -1))}
            />
            <h2 id={`${uid}-title`} className="text-sm font-semibold capitalize" aria-live="polite">
              {monthTitle(shown, locale)}
            </h2>
            <IconButton
              icon={ChevronRight}
              label={t('datePicker.next')}
              tone="neutral"
              onClick={() => moveTo(addMonths(shown, 1))}
            />
          </div>
          <table role="grid" aria-labelledby={`${uid}-title`} className="w-full border-collapse text-center">
            <thead>
              <tr>
                {names.map((name) => (
                  <th
                    key={name.long}
                    scope="col"
                    abbr={name.long}
                    className="pb-1 text-xs font-medium capitalize text-text-muted"
                  >
                    {name.short.replace('.', '')}
                  </th>
                ))}
              </tr>
            </thead>
            <tbody>
              {weeks.map((week, w) => (
                <tr key={w}>
                  {week.map((day, k) => {
                    if (!day) return <td key={k} className="p-0.5" />
                    const iso = toIso(day)
                    const isSelected = iso === value
                    const isToday = iso === today
                    const isOut = outOfRange(iso)
                    return (
                      <td
                        key={k}
                        role="gridcell"
                        tabIndex={iso === focus ? 0 : -1}
                        aria-label={longDate(day, locale)}
                        aria-selected={isSelected}
                        aria-current={isToday ? 'date' : undefined}
                        aria-disabled={isOut || undefined}
                        onClick={() => pick(iso)}
                        onKeyDown={gridKeyDown}
                        className={cx('group p-0.5 outline-none', isOut ? 'cursor-not-allowed' : 'cursor-pointer')}
                      >
                        <span
                          className={cx(
                            'mx-auto flex h-8 w-8 select-none items-center justify-center rounded-control text-sm',
                            'group-focus-visible:outline-2 group-focus-visible:outline-offset-1 group-focus-visible:outline-focus-ring',
                            transition,
                            isOut && 'text-text-muted line-through opacity-50',
                            !isOut && !isSelected && 'group-hover:bg-surface-muted',
                            isSelected && 'bg-primary font-semibold text-on-primary',
                            isToday && !isSelected && 'font-semibold text-text-accent ring-1 ring-primary ring-inset',
                          )}
                        >
                          {day.getUTCDate()}
                        </span>
                      </td>
                    )
                  })}
                </tr>
              ))}
            </tbody>
          </table>
          <div className="mt-2 flex items-center justify-between gap-2 border-t border-border-subtle pt-2">
            <Button variant="ghost" size="sm" disabled={!todayAllowed} onClick={() => pick(today || todayIso())}>
              {t('datePicker.today')}
            </Button>
            <Button
              variant="ghost"
              size="sm"
              className="text-text-muted"
              disabled={!value}
              onClick={() => commit('')}
            >
              {t('datePicker.clear')}
            </Button>
          </div>
        </div>
      )}
    </div>
  )
})

export default DateInput
