import AppLayout from './AppLayout'
import LauncherPage from './LauncherPage'
import NotFoundPage from './NotFoundPage'
import RootLayout from './RootLayout'
import RouteError from './RouteError'
import { authRoutes } from './auth/authRoutes'
import RequireAuth from './auth/RequireAuth'

/**
 * Route tree of the application, built from the modules (see modules.js):
 *
 * - the sign-in pages (app/auth, ADR 0005), open;
 * - behind RequireAuth (open without the identity module):
 * - `/`: the launcher, full screen, one tile per integrated module;
 * - modules that opted into the shell: under AppLayout (the module's own sidebar);
 * - the other modules: as before, each with its own layout;
 * - any unknown URL: the 404 page inside the shell.
 *
 * @param {ReturnType<import('./modules').collectModules>} modules
 */
export function buildAppRoutes(modules) {
  const navs = modules.map((module) => module.nav).filter(Boolean)
  const shellRoutes = modules.filter((module) => module.shell).flatMap((module) => module.routes)
  const ownLayoutRoutes = modules.filter((module) => !module.shell).flatMap((module) => module.routes)

  return [
    {
      path: '/',
      element: <RootLayout />,
      errorElement: <RouteError fullScreen />,
      children: [
        ...authRoutes.open,
        {
          element: <RequireAuth />,
          children: [
            ...authRoutes.signedIn,
            { index: true, element: <LauncherPage navs={navs} /> },
            ...ownLayoutRoutes,
            {
              element: <AppLayout navs={navs} />,
              children: [
                {
                  errorElement: <RouteError />,
                  children: [...shellRoutes, { path: '*', element: <NotFoundPage /> }],
                },
              ],
            },
          ],
        },
      ],
    },
  ]
}
