import { forwardRef } from 'react'
import { cx } from './cx'
import DateInput from './DateInput'
import { useFieldControl } from './fieldContext'
import { controlBase } from './styles'

/**
 * Text input of the kit (machinery look). Inside a Field it gets its id and aria links. A date field
 * (type="date") gets the calendar of the application instead of the browser one (DateInput).
 */
const Input = forwardRef(function Input({ className, type = 'text', ...props }, ref) {
  const controlProps = useFieldControl(props)
  if (type === 'date') return <DateInput ref={ref} className={className} {...controlProps} />
  return <input ref={ref} type={type} className={cx(controlBase, className)} {...controlProps} />
})

export default Input
