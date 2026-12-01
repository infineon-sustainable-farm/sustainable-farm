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

const member = { globalRole: 'MEMBER', moduleRoles: { machinery: ['EDITOR'] } }

describe('useAccess', () => {
  it('allows everything without the identity module', () => {
    const { result } = renderHook(() => useAccess('plants'))
    expect(result.current.canEdit).toBe(true)
  })

  it('reads the module roles of the signed-in user', () => {
    const { result: machinery } = renderHook(() => useAccess('machinery'), { wrapper: wrapper({ enabled: true, user: member }) })
    const { result: plants } = renderHook(() => useAccess('plants'), { wrapper: wrapper({ enabled: true, user: member }) })
    expect(machinery.current.canEdit).toBe(true)
    expect(plants.current.canEdit).toBe(false)
  })

  it('lets a platform admin do everything', () => {
    const admin = { globalRole: 'PLATFORM_ADMIN', moduleRoles: {} }
    const { result } = renderHook(() => useAccess('plants'), { wrapper: wrapper({ enabled: true, user: admin }) })
    expect(result.current.canEdit).toBe(true)
    expect(result.current.isPlatformAdmin).toBe(true)
  })
})
