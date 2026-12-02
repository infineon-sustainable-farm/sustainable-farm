import { createContext } from 'react'

/**
 * The signed-in user, as the modules read it (ADR 0005). Provided by app/auth/AuthProvider.
 *
 * `enabled` is false when the backend has no identity module (detached) or before it answers:
 * the screens then run with full access, as before authentication. `moduleAccess` names the
 * modules the user may open, with its role there and whether that role writes.
 *
 * @type {import('react').Context<{ enabled: boolean, user: null | {
 *   accountId: number, personId: number, fullName: string, email: string,
 *   globalRole: 'PLATFORM_ADMIN' | 'MEMBER', mustChangePassword: boolean,
 *   moduleAccess: Record<string, { role: string, writes: boolean }> } }>}
 */
export const AccessContext = createContext({ enabled: false, user: null })
