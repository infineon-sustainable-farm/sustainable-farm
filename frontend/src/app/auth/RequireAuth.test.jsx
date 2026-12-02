// @vitest-environment jsdom
import { render, screen } from '@testing-library/react'
import { MemoryRouter, Route, Routes } from 'react-router-dom'
import { describe, expect, it } from 'vitest'
import '../../shared/i18n/i18n'
import { AccessContext } from '../../shared/auth/accessContext'
import RequireAuth from './RequireAuth'
import UserMenu from './UserMenu'
import { nextPath } from './authPaths'

function renderAt(path, access) {
  render(
    <AccessContext.Provider value={access}>
      <MemoryRouter initialEntries={[path]}>
        <Routes>
          <Route path="/login" element={<p>login page</p>} />
          <Route path="/change-password" element={<p>change password page</p>} />
          <Route element={<RequireAuth />}>
            <Route path="/machinery" element={<p>machinery screen</p>} />
          </Route>
        </Routes>
      </MemoryRouter>
    </AccessContext.Provider>,
  )
}

const user = { fullName: 'Awa Traoré', globalRole: 'MEMBER', mustChangePassword: false, moduleRoles: {} }

describe('RequireAuth', () => {
  it('opens the screens without the identity module', () => {
    renderAt('/machinery', { enabled: false, user: null })
    expect(screen.getByText('machinery screen')).toBeInTheDocument()
  })

  it('sends a signed-out user to the sign-in page', () => {
    renderAt('/machinery', { enabled: true, user: null })
    expect(screen.getByText('login page')).toBeInTheDocument()
  })

  it('opens the screens to a signed-in user, after a temporary password is changed', () => {
    renderAt('/machinery', { enabled: true, user })
    expect(screen.getByText('machinery screen')).toBeInTheDocument()
  })

  it('asks a temporary password to be changed first', () => {
    renderAt('/machinery', { enabled: true, user: { ...user, mustChangePassword: true } })
    expect(screen.getByText('change password page')).toBeInTheDocument()
  })
})

describe('nextPath', () => {
  it('only goes back to a path of the application', () => {
    expect(nextPath('?next=%2Fmachinery%3Ftab%3D1')).toBe('/machinery?tab=1')
    expect(nextPath('?next=https%3A%2F%2Fevil.example')).toBe('/')
    expect(nextPath('?next=%2F%2Fevil.example')).toBe('/')
    expect(nextPath('')).toBe('/')
    // A platform admin lands on the Administration screen, unless it asked for a page.
    expect(nextPath('', { globalRole: 'PLATFORM_ADMIN' })).toBe('/admin')
    expect(nextPath('?next=%2F', { globalRole: 'PLATFORM_ADMIN' })).toBe('/admin')
    expect(nextPath('?next=%2Fplants', { globalRole: 'PLATFORM_ADMIN' })).toBe('/plants')
    expect(nextPath('', { globalRole: 'MEMBER' })).toBe('/')
  })
})

describe('UserMenu', () => {
  it('shows the signed-in user, and nothing without the identity module', () => {
    const { rerender } = render(
      <AccessContext.Provider value={{ enabled: true, user }}>
        <MemoryRouter><UserMenu /></MemoryRouter>
      </AccessContext.Provider>,
    )
    expect(screen.getByText('Awa Traoré')).toBeInTheDocument()
    expect(screen.getByRole('button', { name: 'Sign out' })).toBeInTheDocument()

    rerender(
      <AccessContext.Provider value={{ enabled: false, user: null }}>
        <MemoryRouter><UserMenu /></MemoryRouter>
      </AccessContext.Provider>,
    )
    expect(screen.queryByText('Awa Traoré')).not.toBeInTheDocument()
  })
})
