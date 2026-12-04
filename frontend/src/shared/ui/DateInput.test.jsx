// @vitest-environment jsdom
import { fireEvent, render, screen } from '@testing-library/react'
import { useState } from 'react'
import { describe, expect, it, vi } from 'vitest'
import Field from './Field'
import Input from './Input'
import Modal from './Modal'
import { todayIso } from './calendar'

function Controlled({ initial = '', onValue = () => {}, ...props }) {
  const [value, setValue] = useState(initial)
  return (
    <Field label="Next due">
      <Input
        type="date"
        name="nextDue"
        value={value}
        onChange={(event) => {
          setValue(event.target.value)
          onValue(event.target.name, event.target.value)
        }}
        {...props}
      />
    </Field>
  )
}

const openCalendar = () => fireEvent.click(screen.getByRole('button', { name: /Choose a date/ }))

describe('DateInput (Input type="date")', () => {
  it('keeps the native date field, labelled by its Field, so the date can still be typed', () => {
    const onValue = vi.fn()
    render(<Controlled onValue={onValue} />)
    const input = screen.getByLabelText('Next due')
    expect(input).toHaveAttribute('type', 'date')
    fireEvent.change(input, { target: { value: '2026-12-24' } })
    expect(onValue).toHaveBeenCalledWith('nextDue', '2026-12-24')
  })

  it('opens the calendar of the application on the month of the value, the day selected', () => {
    render(<Controlled initial="2026-08-31" />)
    openCalendar()
    const dialog = screen.getByRole('dialog', { name: 'Choose a date' })
    expect(dialog).toHaveTextContent('August 2026')
    expect(screen.getByRole('gridcell', { name: 'Monday, August 31, 2026' })).toHaveAttribute('aria-selected', 'true')
    expect(screen.getByRole('button', { name: /Choose a date/ })).toHaveAttribute('aria-expanded', 'true')
  })

  it('picking a day sends it to onChange like a typed date, and closes', () => {
    const onValue = vi.fn()
    render(<Controlled initial="2026-08-31" onValue={onValue} />)
    openCalendar()
    fireEvent.click(screen.getByRole('gridcell', { name: 'Thursday, August 20, 2026' }))
    expect(onValue).toHaveBeenCalledWith('nextDue', '2026-08-20')
    expect(screen.getByLabelText('Next due')).toHaveValue('2026-08-20')
    expect(screen.queryByRole('dialog')).not.toBeInTheDocument()
  })

  it('"Today" picks today and "Clear" empties the field', () => {
    const onValue = vi.fn()
    render(<Controlled initial="2026-08-31" onValue={onValue} />)
    openCalendar()
    fireEvent.click(screen.getByRole('button', { name: 'Today' }))
    expect(onValue).toHaveBeenLastCalledWith('nextDue', todayIso())

    openCalendar()
    fireEvent.click(screen.getByRole('button', { name: 'Clear' }))
    expect(onValue).toHaveBeenLastCalledWith('nextDue', '')
  })

  it('moves with the keyboard and changes month', () => {
    render(<Controlled initial="2026-08-31" />)
    openCalendar()
    const day = screen.getByRole('gridcell', { name: 'Monday, August 31, 2026' })
    expect(day).toHaveFocus()
    fireEvent.keyDown(day, { key: 'ArrowRight' })
    expect(screen.getByRole('dialog')).toHaveTextContent('September 2026')
    expect(screen.getByRole('gridcell', { name: 'Tuesday, September 1, 2026' })).toHaveFocus()
    fireEvent.click(screen.getByRole('button', { name: 'Previous month' }))
    expect(screen.getByRole('dialog')).toHaveTextContent('August 2026')
  })

  it('days outside min / max cannot be picked', () => {
    const onValue = vi.fn()
    render(<Controlled initial="2026-08-20" min="2026-08-10" onValue={onValue} />)
    openCalendar()
    const before = screen.getByRole('gridcell', { name: 'Wednesday, August 5, 2026' })
    expect(before).toHaveAttribute('aria-disabled', 'true')
    fireEvent.click(before)
    expect(onValue).not.toHaveBeenCalled()
  })

  it('Escape closes the calendar, not the dialog around the field', () => {
    const onClose = vi.fn()
    render(
      <Modal open title="Maintenance" onClose={onClose}>
        <Controlled initial="2026-08-31" />
      </Modal>,
    )
    openCalendar()
    fireEvent.keyDown(screen.getByRole('gridcell', { name: 'Monday, August 31, 2026' }), { key: 'Escape' })
    expect(screen.queryByRole('dialog', { name: 'Choose a date' })).not.toBeInTheDocument()
    expect(onClose).not.toHaveBeenCalled()
    expect(screen.getByRole('button', { name: /Choose a date/ })).toHaveFocus()
  })

  it('a disabled field has a disabled calendar button', () => {
    render(<Controlled disabled />)
    expect(screen.getByRole('button', { name: /Choose a date/ })).toBeDisabled()
  })
})
