// @vitest-environment jsdom
import { renderHook } from '@testing-library/react'
import { describe, expect, it } from 'vitest'
import { AccessContext } from './accessContext'
import { useAccess } from './useAccess'

function wrapper(value) {
  return function Wrapper({ children }) {
    return <AccessContext.Provider value={value}>{children}</AccessContext.Provider>
  }
}

const member = {
  globalRole: 'MEMBER',
  moduleAccess: { machinery: { role: 'EDITOR', writes: true }, plants: { role: 'VIEWER', writes: false } },
}

function access(module, user) {
  return renderHook(() => useAccess(module), { wrapper: wrapper({ enabled: true, user }) }).result.current
}

describe('useAccess', () => {
  it('allows everything without the identity module', () => {
    const { result } = renderHook(() => useAccess('plants'))
    expect(result.current.canView).toBe(true)
    expect(result.current.canEdit).toBe(true)
  })

  it('reads the role of the signed-in user in each module', () => {
    expect(access('machinery', member)).toMatchObject({ canView: true, canEdit: true, role: 'EDITOR' })
    expect(access('plants', member)).toMatchObject({ canView: true, canEdit: false, role: 'VIEWER' })
    expect(access('sitesecurity', member)).toMatchObject({ canView: false, canEdit: false, role: null })
    expect(access('plants', member).hasRole('VIEWER')).toBe(true)
    expect(access('plants', member).hasRole('EDITOR')).toBe(false)
  })

  it('lets a platform admin do everything', () => {
    const admin = { globalRole: 'PLATFORM_ADMIN', moduleAccess: {} }
    expect(access('plants', admin)).toMatchObject({ canView: true, canEdit: true, isPlatformAdmin: true })
  })
})
