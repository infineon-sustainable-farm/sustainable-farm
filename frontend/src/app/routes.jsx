import AppLayout from './AppLayout'
import LauncherPage from './LauncherPage'
import NotFoundPage from './NotFoundPage'
import RootLayout from './RootLayout'
import RouteError from './RouteError'
import { authRoutes } from './auth/authRoutes'
import RequireAuth from './auth/RequireAuth'
import RequireModuleAccess from './RequireModuleAccess'

/**
 * Route tree of the application, built from the modules (see modules.js):
 *
 * - the sign-in pages (app/auth, ADR 0005) and the public routes of the modules, open;
 * - behind RequireAuth (open without the identity module):
 * - `/`: the launcher, full screen, one tile per integrated module;
 * - modules that opted into the shell: under AppLayout (the module's own sidebar);
 * - the other modules: as before, each with its own layout;
 * - each module behind RequireModuleAccess: only the users with a role in it (ADR 0005);
 * - any unknown URL: the 404 page inside the shell.
 *
 * @param {ReturnType<import('./modules').collectModules>} modules
 */
export function buildAppRoutes(modules) {
  const navs = modules.map((module) => module.nav).filter(Boolean)
  const shellRoutes = modules.filter((module) => module.shell).map(guarded)
  const ownLayoutRoutes = modules.filter((module) => !module.shell).map(guarded)

  return [
    {
      path: '/',
      element: <RootLayout />,
      errorElement: <RouteError fullScreen />,
      children: [
        ...authRoutes.open,
        ...modules.flatMap((module) => module.publicRoutes ?? []),
        {
          element: <RequireAuth />,
          children: [
            ...authRoutes.signedIn(navs),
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

/** The routes of a module, behind its access check when it has a `nav` (its module id). */
function guarded(module) {
  if (!module.nav) return { children: module.routes }
  return { element: <RequireModuleAccess module={module.nav.id} />, children: module.routes }
}
