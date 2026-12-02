// @vitest-environment jsdom
import { fireEvent, render, screen } from '@testing-library/react'
import { useState } from 'react'
import { describe, expect, it, vi } from 'vitest'
import SegmentedControl from './SegmentedControl'

const OPTIONS = [
  { value: '', label: 'None' },
  { value: 'VIEWER', label: 'Reader' },
  { value: 'EDITOR', label: 'Editor' },
]

function Controlled({ onChange = () => {}, ...props }) {
  const [value, setValue] = useState('')
  return (
    <SegmentedControl
      options={OPTIONS}
      value={value}
      onChange={(next) => { setValue(next); onChange(next) }}
      label="Role in Plants"
      {...props}
    />
  )
}

describe('SegmentedControl', () => {
  it('is a named radio group with the chosen option checked', () => {
    render(<Controlled />)
    expect(screen.getByRole('radiogroup', { name: 'Role in Plants' })).toBeInTheDocument()
    expect(screen.getByRole('radio', { name: 'None' })).toHaveAttribute('aria-checked', 'true')
    expect(screen.getByRole('radio', { name: 'Reader' })).toHaveAttribute('aria-checked', 'false')
  })

  it('chooses an option on click', () => {
    const onChange = vi.fn()
    render(<Controlled onChange={onChange} />)
    fireEvent.click(screen.getByRole('radio', { name: 'Editor' }))
    expect(onChange).toHaveBeenCalledWith('EDITOR')
    expect(screen.getByRole('radio', { name: 'Editor' })).toHaveAttribute('aria-checked', 'true')
  })

  it('keeps one tab stop and moves with the arrows', () => {
    render(<Controlled />)
    const radios = screen.getAllByRole('radio')
    expect(radios.map((radio) => radio.tabIndex)).toEqual([0, -1, -1])
    fireEvent.keyDown(radios[0], { key: 'ArrowRight' })
    expect(screen.getByRole('radio', { name: 'Reader' })).toHaveAttribute('aria-checked', 'true')
    fireEvent.keyDown(radios[1], { key: 'End' })
    expect(screen.getByRole('radio', { name: 'Editor' })).toHaveAttribute('aria-checked', 'true')
    fireEvent.keyDown(radios[2], { key: 'ArrowRight' })
    expect(screen.getByRole('radio', { name: 'None' })).toHaveAttribute('aria-checked', 'true')
  })

  it('does nothing when disabled', () => {
    const onChange = vi.fn()
    render(<Controlled onChange={onChange} disabled />)
    fireEvent.click(screen.getByRole('radio', { name: 'Editor' }))
    expect(onChange).not.toHaveBeenCalled()
  })
})
