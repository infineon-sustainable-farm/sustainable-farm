import { useRef } from 'react'
import { cx } from './cx'
import { focusRing, transition } from './styles'

// Built on the look of Tabs: a muted track, the chosen option raised on a white surface, in bold and
// with a shadow, so the choice is not carried by colour only.

/**
 * One choice among 2 to 5 options, all visible, applied at once (WAI-ARIA radio group): one tab
 * stop, Left/Right and Up/Down arrows move and choose, Home and End go to the ends.
 *
 * @param {object} props
 * @param {Array<{ value: string, label: import('react').ReactNode, disabled?: boolean }>} props.options
 * @param {string} props.value - the chosen option.
 * @param {(value: string) => void} props.onChange
 * @param {string} props.label - translated name of the group.
 * @param {boolean} [props.disabled]
 * @param {'sm'|'md'} [props.size='md']
 * @param {boolean} [props.fullWidth] - the options share the whole width.
 */
function SegmentedControl({ options, value, onChange, label, disabled = false, size = 'md', fullWidth = false, className }) {
  const refs = useRef(new Map())
  const enabled = options.filter((option) => !option.disabled)

  function choose(next) {
    if (!next || disabled) return
    if (next.value !== value) onChange(next.value)
    refs.current.get(next.value)?.focus()
  }

  function onKeyDown(event) {
    const index = enabled.findIndex((option) => option.value === value)
    const keys = {
      ArrowRight: enabled[(index + 1) % enabled.length],
      ArrowDown: enabled[(index + 1) % enabled.length],
      ArrowLeft: enabled[(index - 1 + enabled.length) % enabled.length],
      ArrowUp: enabled[(index - 1 + enabled.length) % enabled.length],
      Home: enabled[0],
      End: enabled[enabled.length - 1],
    }
    if (!(event.key in keys)) return
    event.preventDefault()
    choose(keys[event.key])
  }

  const tabStop = options.some((option) => option.value === value && !option.disabled) ? value : enabled[0]?.value

  return (
    <div
      role="radiogroup"
      aria-label={label}
      aria-disabled={disabled || undefined}
      onKeyDown={onKeyDown}
      className={cx(
        'inline-flex gap-1 rounded-control bg-surface-muted p-1',
        fullWidth && 'flex w-full',
        disabled && 'opacity-60',
        className,
      )}
    >
      {options.map((option) => {
        const checked = option.value === value
        return (
          <button
            key={option.value}
            ref={(node) => {
              if (node) refs.current.set(option.value, node)
              else refs.current.delete(option.value)
            }}
            type="button"
            role="radio"
            aria-checked={checked}
            tabIndex={option.value === tabStop ? 0 : -1}
            disabled={disabled || option.disabled}
            onClick={() => choose(option)}
            className={cx(
              'inline-flex cursor-pointer items-center justify-center whitespace-nowrap rounded-control px-3 text-sm pointer-coarse:min-h-11',
              size === 'sm' ? 'min-h-8' : 'min-h-9',
              fullWidth && 'flex-1',
              'disabled:cursor-not-allowed',
              checked ? 'bg-surface-raised font-semibold text-text shadow-raised' : 'font-medium text-text-muted enabled:hover:text-text',
              focusRing,
              transition,
            )}
          >
            {option.label}
          </button>
        )
      })}
    </div>
  )
}

export default SegmentedControl
