// @vitest-environment jsdom
import { render, screen } from '@testing-library/react'
import { MemoryRouter, Route, Routes } from 'react-router-dom'
import { describe, expect, it } from 'vitest'
import i18n from '../shared/i18n/i18n'
import { AccessContext } from '../shared/auth/accessContext'
import RequireModuleAccess from './RequireModuleAccess'

function renderAt(access) {
  render(
    <AccessContext.Provider value={access}>
      <MemoryRouter initialEntries={['/plants']}>
        <Routes>
          <Route element={<RequireModuleAccess module="plants" />}>
            <Route path="/plants" element={<p>Plants screen</p>} />
          </Route>
        </Routes>
      </MemoryRouter>
    </AccessContext.Provider>,
  )
}

describe('RequireModuleAccess', () => {
  it('opens the module to a user with a role in it', () => {
    renderAt({ enabled: true, user: { globalRole: 'MEMBER', moduleAccess: { plants: { role: 'VIEWER', writes: false } } } })
    expect(screen.getByText('Plants screen')).toBeInTheDocument()
  })

  it('tells a user without a role that it has no access, instead of the screens', () => {
    renderAt({ enabled: true, user: { globalRole: 'MEMBER', moduleAccess: { machinery: { role: 'EDITOR', writes: true } } } })
    expect(screen.queryByText('Plants screen')).not.toBeInTheDocument()
    expect(screen.getByText(i18n.t('auth.noModuleAccess.title'))).toBeInTheDocument()
    expect(screen.getByRole('button', { name: i18n.t('auth.noModuleAccess.home') })).toBeInTheDocument()
  })

  it('stays open without the identity module', () => {
    renderAt({ enabled: false, user: null })
    expect(screen.getByText('Plants screen')).toBeInTheDocument()
  })
})
