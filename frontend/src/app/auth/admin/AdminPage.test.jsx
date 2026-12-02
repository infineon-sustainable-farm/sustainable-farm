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
  return { ...original, authApi: { ...original.authApi, people: vi.fn(), catalogs: vi.fn(), personAccess: vi.fn(), setModuleRole: vi.fn(), createUser: vi.fn() } }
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

  it('gives a role in a module in one click, from the person dialog', async () => {
    renderAdmin(admin)
    fireEvent.click(await screen.findByRole('button', { name: `${i18n.t('auth.admin.actions.manage')} Lassina Dao` }))
    const dialog = await screen.findByRole('dialog')
    const plants = await within(dialog).findByRole('radiogroup', { name: i18n.t('auth.access.roleIn', { module: 'Plants' }) })
    expect(within(plants).getByRole('radio', { name: i18n.t('auth.access.noModuleAccess') })).toHaveAttribute('aria-checked', 'true')
    fireEvent.click(within(plants).getByRole('radio', { name: i18n.t('auth.moduleRole.VIEWER') }))
    await vi.waitFor(() => expect(authApi.setModuleRole).toHaveBeenCalledWith(9, 'plants', 'VIEWER'))
    const machinery = within(dialog).getByRole('radiogroup', { name: i18n.t('auth.access.roleIn', { module: 'Machinery' }) })
    expect(within(machinery).getByRole('radio', { name: i18n.t('auth.moduleRole.EDITOR') })).toHaveAttribute('aria-checked', 'true')
  })

  it('puts the next step of each person on its row and counts what needs attention', async () => {
    renderAdmin(admin)
    expect(await screen.findByRole('button', { name: `${i18n.t('auth.admin.actions.invite')} Souleymane Barro` })).toBeInTheDocument()
    expect(screen.getByText(`${i18n.t('auth.admin.filters.none')} (1)`)).toBeInTheDocument()
    fireEvent.click(screen.getByRole('radio', { name: `${i18n.t('auth.admin.filters.none')} (1)` }))
    const table = screen.getByRole('table', { name: i18n.t('auth.admin.tabs.people') })
    expect(within(table).queryByText('Lassina Dao')).not.toBeInTheDocument()
    expect(within(table).getByText('Souleymane Barro')).toBeInTheDocument()
  })

  it('adds a user with its modules in one go', async () => {
    authApi.createUser.mockResolvedValue({
      account: { fullName: 'Awa New', email: 'awa@example.test', status: 'INVITED' },
      linkPath: '/accept-invitation?token=abc', emailSent: false,
    })
    renderAdmin(admin)
    fireEvent.click(screen.getByRole('button', { name: i18n.t('auth.admin.add.title') }))
    const dialog = await screen.findByRole('dialog')
    fireEvent.change(within(dialog).getByLabelText(new RegExp(i18n.t('auth.admin.add.fullName'))), { target: { value: 'Awa New' } })
    fireEvent.change(within(dialog).getByLabelText(new RegExp(i18n.t('auth.fields.email'))), { target: { value: 'awa@example.test' } })
    const plants = await within(dialog).findByRole('radiogroup', { name: i18n.t('auth.access.roleIn', { module: 'Plants' }) })
    fireEvent.click(within(plants).getByRole('radio', { name: i18n.t('auth.moduleRole.EDITOR') }))
    fireEvent.click(within(dialog).getByRole('button', { name: i18n.t('auth.admin.add.submit') }))
    await vi.waitFor(() => expect(authApi.createUser).toHaveBeenCalledWith({
      fullName: 'Awa New', email: 'awa@example.test', globalRole: 'MEMBER', moduleRoles: { plants: 'EDITOR' },
    }))
    expect(await within(dialog).findByText(i18n.t('auth.admin.add.created', { name: 'Awa New' }))).toBeInTheDocument()
    expect(within(dialog).getByText(/accept-invitation\?token=abc/)).toBeInTheDocument()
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
