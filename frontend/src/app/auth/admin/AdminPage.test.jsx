// @vitest-environment jsdom
import { fireEvent, render, screen, within } from '@testing-library/react'
import { QueryClient, QueryClientProvider } from '@tanstack/react-query'
import { MemoryRouter } from 'react-router-dom'
import { beforeEach, describe, expect, it, vi } from 'vitest'
import i18n from '../../../shared/i18n/i18n'
import { AccessContext } from '../../../shared/auth/accessContext'
import { ToastProvider } from '../../../shared/ui'
import { authApi } from '../authApi'
import AdminPage from './AdminPage'

vi.mock('../authApi', async (importOriginal) => {
  const original = await importOriginal()
  return { ...original, authApi: { ...original.authApi, people: vi.fn(), catalogs: vi.fn(), personAccess: vi.fn(), setModuleRole: vi.fn() } }
})

const CATALOGS = [
  { module: 'farm', sharedReads: true, roles: [{ code: 'VIEWER', writes: false }, { code: 'EDITOR', writes: true }] },
  { module: 'machinery', sharedReads: false, roles: [{ code: 'VIEWER', writes: false }, { code: 'EDITOR', writes: true }] },
  { module: 'plants', sharedReads: false, roles: [{ code: 'VIEWER', writes: false }, { code: 'EDITOR', writes: true }] },
]
const LASSINA = {
  personId: 9, fullName: 'Lassina Dao', email: 'lassina@example.test',
  account: { accountId: 19, status: 'ACTIVE', globalRole: 'MEMBER' }, moduleRoles: { machinery: 'EDITOR' },
}
const SOULEYMANE = { personId: 3, fullName: 'Souleymane Barro', email: null, account: null, moduleRoles: {} }

function renderAdmin(user) {
  const client = new QueryClient({ defaultOptions: { queries: { retry: false } } })
  render(
    <QueryClientProvider client={client}>
      <ToastProvider>
        <AccessContext.Provider value={{ enabled: true, user }}>
          <MemoryRouter>
            <AdminPage />
          </MemoryRouter>
        </AccessContext.Provider>
      </ToastProvider>
    </QueryClientProvider>,
  )
}

const admin = { fullName: 'Aminata Konate', globalRole: 'PLATFORM_ADMIN', moduleAccess: {} }

describe('AdminPage', () => {
  beforeEach(() => {
    authApi.people.mockResolvedValue([LASSINA, SOULEYMANE])
    authApi.catalogs.mockResolvedValue(CATALOGS)
    authApi.personAccess.mockResolvedValue(LASSINA)
    authApi.setModuleRole.mockResolvedValue({ ...LASSINA, moduleRoles: { machinery: 'EDITOR', plants: 'VIEWER' } })
  })

  it('is refused to a user who is not a platform admin', () => {
    renderAdmin({ fullName: 'Lassina Dao', globalRole: 'MEMBER', moduleAccess: {} })
    expect(screen.getByText(i18n.t('auth.admin.forbiddenTitle'))).toBeInTheDocument()
    expect(authApi.people).not.toHaveBeenCalled()
  })

  it('lists the people with their account, and filters them', async () => {
    renderAdmin(admin)
    const table = await screen.findByRole('table', { name: i18n.t('auth.admin.tabs.people') })
    expect(await within(table).findByText('Lassina Dao')).toBeInTheDocument()
    expect(within(table).getByText('Souleymane Barro')).toBeInTheDocument()
    expect(within(table).getByText(i18n.t('auth.access.noAccount'))).toBeInTheDocument()

    fireEvent.change(screen.getByLabelText(i18n.t('auth.admin.search')), { target: { value: 'lassina' } })
    expect(within(table).queryByText('Souleymane Barro')).not.toBeInTheDocument()
  })

  it('gives a role in a module from the access dialog, one role per module', async () => {
    renderAdmin(admin)
    fireEvent.click(await screen.findByRole('button', { name: i18n.t('auth.admin.manage', { name: 'Lassina Dao' }) }))
    const dialog = await screen.findByRole('dialog')
    const plants = await within(dialog).findByRole('combobox', { name: i18n.t('auth.access.roleIn', { module: 'Plants' }) })
    expect(plants).toHaveValue('')
    fireEvent.change(plants, { target: { value: 'VIEWER' } })
    await vi.waitFor(() => expect(authApi.setModuleRole).toHaveBeenCalledWith(9, 'plants', 'VIEWER'))
    expect(within(dialog).getByRole('combobox', { name: i18n.t('auth.access.roleIn', { module: 'Machinery' }) })).toHaveValue('EDITOR')
  })

  it('shows who may open a module', async () => {
    renderAdmin(admin)
    fireEvent.click(await screen.findByRole('tab', { name: i18n.t('auth.admin.tabs.modules') }))
    const module = screen.getByLabelText(i18n.t('auth.admin.module'))
    await within(module).findByRole('option', { name: 'Machinery' })
    expect(module).toHaveValue('machinery')
    fireEvent.change(module, { target: { value: 'plants' } })
    expect(await screen.findByRole('table', { name: 'Plants' })).toBeInTheDocument()
    fireEvent.change(module, { target: { value: 'machinery' } })
    const table = await screen.findByRole('table', { name: 'Machinery' })
    expect(within(table).getByText('Lassina Dao')).toBeInTheDocument()
    expect(within(table).queryByText('Souleymane Barro')).not.toBeInTheDocument()
  })
})
