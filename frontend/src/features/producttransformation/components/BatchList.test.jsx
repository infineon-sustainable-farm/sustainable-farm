// @vitest-environment jsdom
// DOM environment and cleanup are declared locally so this module does not depend on
// extra Vitest configuration (same approach as the Water Supply view tests).
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';
import { cleanup, fireEvent, render, screen, waitFor, within } from '@testing-library/react';
import { MemoryRouter } from 'react-router-dom';
import BatchList from './BatchList';
import { AccessContext } from '../../../shared/auth/accessContext';
import { batchApi } from '../api/batchApi';

vi.mock('../api/batchApi', () => ({
  batchApi: {
    getAllBatches: vi.fn(),
    advanceBatchStatus: vi.fn(),
  },
}));

afterEach(cleanup);

const BATCHES = [
  {
    batchId: 'B-001',
    harvestDate: '2026-10-01',
    mangoVariety: 'KEITT',
    harvestQuantityKg: 520,
    currentStatus: 'WASHING',
    farmId: 'FARM-1',
    blockId: 'BLOCK-1',
  },
  {
    batchId: 'B-002',
    harvestDate: '2026-10-02',
    mangoVariety: 'KENT',
    harvestQuantityKg: 480.5,
    currentStatus: 'SHIPPED',
    farmId: 'FARM-2',
    blockId: 'BLOCK-2',
  },
];

beforeEach(() => {
  vi.clearAllMocks();
  batchApi.getAllBatches.mockResolvedValue(BATCHES.map((batch) => ({ ...batch })));
  batchApi.advanceBatchStatus.mockResolvedValue({});
});

const renderAs = (role) =>
  render(
    <AccessContext.Provider
      value={{
        enabled: true,
        user: {
          globalRole: 'MEMBER',
          moduleAccess: { producttransformation: { role, writes: true } },
        },
      }}
    >
      <MemoryRouter>
        <BatchList />
      </MemoryRouter>
    </AccessContext.Provider>,
  );

describe('BatchList', () => {
  it('loads and renders batches with quantity, status and origin', async () => {
    render(<MemoryRouter><BatchList /></MemoryRouter>);

    // The loading state is a skeleton table: wait for the rows before reading the table.
    await screen.findByText('B-001');
    const table = screen.getByRole('table');
    expect(within(table).getByText('B-001')).toBeTruthy();
    expect(within(table).getByText('B-002')).toBeTruthy();
    expect(within(table).getByText('KEITT')).toBeTruthy();
    expect(within(table).getByText('520.00 kg')).toBeTruthy();
    expect(within(table).getByText('480.50 kg')).toBeTruthy();
    expect(within(table).getByText('WASHING')).toBeTruthy();
    expect(within(table).getByText('FARM-1 / BLOCK-1')).toBeTruthy();
  });

  it('filters batches by status', async () => {
    render(<MemoryRouter><BatchList /></MemoryRouter>);
    await screen.findByText('B-001');

    fireEvent.change(screen.getByRole('combobox'), { target: { value: 'SHIPPED' } });

    expect(screen.queryByText('B-001')).toBeNull();
    expect(screen.getByText('B-002')).toBeTruthy();
    expect(screen.getByText('1 batches')).toBeTruthy();
  });

  it('advances an eligible batch and reloads the list', async () => {
    render(<MemoryRouter><BatchList /></MemoryRouter>);
    await screen.findByText('B-001');

    const row = screen.getByText('B-001').closest('tr');
    fireEvent.click(within(row).getByRole('button', { name: /Advance/i }));

    await waitFor(() => expect(batchApi.advanceBatchStatus).toHaveBeenCalledWith('B-001'));
    await waitFor(() => expect(batchApi.getAllBatches).toHaveBeenCalledTimes(2));
  });

  it('does not offer Advance for shipped or rejected batches', async () => {
    render(<MemoryRouter><BatchList /></MemoryRouter>);
    await screen.findByText('B-002');

    const shippedRow = screen.getByText('B-002').closest('tr');
    expect(within(shippedRow).queryByRole('button', { name: /Advance/i })).toBeNull();
  });

  it('shows the empty state when there are no batches', async () => {
    batchApi.getAllBatches.mockResolvedValueOnce([]);

    render(<MemoryRouter><BatchList /></MemoryRouter>);

    expect(await screen.findByText('No batches found')).toBeTruthy();
  });

  it('surfaces a failed status advance without losing the table', async () => {
    batchApi.advanceBatchStatus.mockRejectedValueOnce(new Error('QC pending'));

    render(<MemoryRouter><BatchList /></MemoryRouter>);
    await screen.findByText('B-001');

    const row = screen.getByText('B-001').closest('tr');
    fireEvent.click(within(row).getByRole('button', { name: /Advance/i }));

    expect(
      await screen.findByText(
        'Failed to advance batch status. Please check QC requirements.',
      ),
    ).toBeTruthy();
    expect(screen.getByText('B-001')).toBeTruthy();
  });

  it('shows an error state and retries the load', async () => {
    batchApi.getAllBatches.mockRejectedValueOnce(new Error('Network down'));

    render(<MemoryRouter><BatchList /></MemoryRouter>);

    expect(await screen.findByText('Network down')).toBeTruthy();

    fireEvent.click(screen.getByRole('button', { name: /Try again/i }));

    expect(await screen.findByText('B-001')).toBeTruthy();
  });

  it('renders a 401 from the API as an error state instead of crashing', async () => {
    const unauthorized = Object.assign(new Error('Unauthorized'), { status: 401 });
    batchApi.getAllBatches.mockRejectedValueOnce(unauthorized);

    render(<MemoryRouter><BatchList /></MemoryRouter>);

    expect(await screen.findByText('Unauthorized')).toBeTruthy();
    expect(screen.getByRole('button', { name: /Try again/i })).toBeTruthy();
  });

  it('hides Advance from a role that cannot manage batches', async () => {
    renderAs('OPERATOR');
    await screen.findByText('B-001');

    const row = screen.getByText('B-001').closest('tr');
    expect(within(row).queryByRole('button', { name: /Advance/i })).toBeNull();
  });

  it('shows Advance to a supervisor', async () => {
    renderAs('SUPERVISOR');
    await screen.findByText('B-001');

    const row = screen.getByText('B-001').closest('tr');
    expect(within(row).getByRole('button', { name: /Advance/i })).toBeTruthy();
  });
});
