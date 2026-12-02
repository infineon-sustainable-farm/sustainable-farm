import AdminPage from './admin/AdminPage'
import ChangePasswordPage from './ChangePasswordPage'
import LoginPage from './LoginPage'
import SetPasswordPage from './SetPasswordPage'

/**
 * Routes of the sign-in (ADR 0005): `open` ones reachable signed out, `signedIn` ones behind
 * RequireAuth. Without the identity module they lead back to the launcher or stay unused.
 */
export const authRoutes = {
  open: [
    { path: 'login', element: <LoginPage /> },
    { path: 'accept-invitation', element: <SetPasswordPage mode="invitation" /> },
    { path: 'reset-password', element: <SetPasswordPage mode="reset" /> },
  ],
  /** @param {object[]} navs the `nav` exports of the modules, for the Administration screen */
  signedIn: (navs) => [
    { path: 'change-password', element: <ChangePasswordPage /> },
    { path: 'admin', element: <AdminPage navs={navs} /> },
  ],
}
