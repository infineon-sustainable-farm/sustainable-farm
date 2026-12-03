/**
 * Reads the modules discovered in src/features/<module>/routes.jsx.
 *
 * Each routes.jsx exports its route tree as default and, when the module is integrated, a `nav`:
 *
 *   export const nav = {
 *     id: 'machinery',                      // module folder name
 *     basePath: '/machinery',               // URL of the module home
 *     icon: Tractor,                        // lucide component, launcher tile and sidebar group
 *     nameKey: 'machinery:name',            // translated module name
 *     items: [{ to, labelKey, icon, end, sectionKey, roles }], // sidebar links of the module,
 *                                           // `end` for its home, `sectionKey` optional (see
 *                                           // below), `roles` optional: the module roles that
 *                                           // see the link (pair it with RequireModuleRole)
 *     shell: true,                          // optional: render the module inside AppLayout
 *     sidebarFooter: LowStockNotifications, // optional: component rendered at the bottom of the
 *                                           // sidebar, above the language switcher, while the
 *                                           // module is the current one (shell modules only)
 *   }
 *
 * Sections: an item may carry a `sectionKey` (translation key of a heading). Consecutive items
 * with the same `sectionKey` are grouped under that heading in the sidebar, in the order of
 * `items`; items without one stay flat. A module whose items have no `sectionKey` renders as a
 * flat list, as before. Headings show only for the current module.
 *
 * Public routes: a module may also export `publicRoutes`, a route tree open without an account
 * and outside the shell (the visitor survey of the tablet). The backend route it calls must be a
 * `@PublicEndpoint`; everything else stays behind the sign-in.
 *
 * A module opts into the shared shell with `nav.shell = true` or `export const useAppShell = true`.
 * Until then it keeps its own layout. Modules without `nav` (sitesecurity, cropstorage, A12) are
 * routed but appear neither in the sidebar nor on the launcher.
 *
 * @param {Record<string, { default?: object[], nav?: object, useAppShell?: boolean }>} files
 *   result of import.meta.glob('../features/*\/routes.jsx', { eager: true }), or fakes in tests.
 * @returns {{ routes: object[], publicRoutes: object[], nav: object | null, shell: boolean }[]}
 */
export function collectModules(files) {
  return Object.keys(files)
    .sort()
    .map((path) => {
      const file = files[path]
      const nav = file.nav ?? null
      return {
        routes: file.default ?? [],
        publicRoutes: file.publicRoutes ?? [],
        nav,
        shell: Boolean(nav?.shell || file.useAppShell),
      }
    })
}
