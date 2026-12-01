import { useContext } from 'react'
import { AccessContext } from '../../shared/auth/accessContext'

const NO_AUTH = {
  loading: false,
  failed: false,
  retry: () => {},
  signIn: async () => null,
  signOut: async () => {},
  refreshUser: async () => {},
}

/** The auth state of AuthProvider, with sign-in and sign-out; open access without a provider. */
export function useAuth() {
  return { ...NO_AUTH, ...useContext(AccessContext) }
}
