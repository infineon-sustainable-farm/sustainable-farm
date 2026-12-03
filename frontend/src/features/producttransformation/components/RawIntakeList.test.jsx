// @vitest-environment jsdom
// DOM environment and cleanup are declared locally so this module does not depend on
// extra Vitest configuration (same approach as the Water Supply view tests).
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';
import { cleanup, fireEvent, render, screen, waitFor, within } from '@testing-library/react';
import { MemoryRouter } from 'react-router-dom';
import RawIntakeList from './RawIntakeList';
import { LocationProbe } from '../../../test/LocationProbe';
import { AccessContext } from '../../../shared/auth/accessContext';
import { rawIntakeApi } from '../api/rawIntakeApi';
import { batchApi } from '../api/batchApi';
import { siteApi } from '../api/siteApi';
import { varietyApi } from '../api/varietyApi';

vi.mock('../api/rawIntakeApi', () => ({
  rawIntakeApi: {
    getAllRawIntakes: vi.fn(),
    createRawIntake: vi.fn(),
    updateRawIntake: vi.fn(),
    deleteRawIntake: vi.fn(),
  },
}));

vi.mock('../../../shared/api/persons', () => ({
  fetchPersons: vi.fn(() => Promise.resolve([
    { id: 3, fullName: 'Issa' },
    { id: 5, fullName: 'Moussa' },
  ])),
}));

vi.mock('../api/batchApi', () => ({
  batchApi: {
    getAllBatches: vi.fn(),
  },
}));

vi.mock('../api/siteApi', () => ({
  siteApi: {
    getFarms: vi.fn(),
    getFields: vi.fn(),
  },
}));

vi.mock('../api/varietyApi', () => ({
  varietyApi: {
    getVarieties: vi.fn(),
  },
}));

afterEach(cleanup);

const FARMS = [
  { id: 1, name: 'Farm A' },
  { id: 2, name: 'Farm C' },
];

const FIELDS = [
  { id: 10, farmId: 1, code: 'BLOCK A', name: 'Block A' },
  { id: 11, farmId: 2, code: 'C1', name: 'North field' },
  { id: 12, farmId: 2, code: null, name: 'Field without code' },
];

// The plants variety catalogue, as GET /api/plants/variety-references serves it.
const VARIETIES = [
  { id: 3, varietyKey: 'AMELIE', varietyName: 'Amelie' },
  { id: 1, varietyKey: 'KEITT', varietyName: 'Keitt' },
  { id: 2, varietyKey: 'KENT', varietyName: 'Kent' },
  { id: 4, varietyKey: 'TOMMY', varietyName: 'Tommy Atkins' },
];

const INTAKES = [
  {
    intakeId: 'RI-1',
    batchId: 'B-001',
    sourceFarm: 'Farm A',
    sourceBlock: 'Block A',
    intakeDate: '2026-10-01',
    receivedQuantityKg: 520,
    receivedVariety: 'KEITT',
    receivedGrade: 'A',
    intakeOperator: 'Moussa',
    intakeOperatorPersonId: 5,
  },
  {
    intakeId: 'RI-2',
    batchId: 'B-002',
    sourceFarm: 'Farm B',
    sourceBlock: 'Block B',
    intakeDate: '2026-11-01',
    receivedQuantityKg: 480.5,
    receivedVariety: 'KENT',
    receivedGrade: 'B',
    intakeOperator: 'Awa',
  },
];

beforeEach(() => {
  vi.clearAllMocks();
  rawIntakeApi.getAllRawIntakes.mockResolvedValue(INTAKES.map((item) => ({ ...item })));
  rawIntakeApi.createRawIntake.mockResolvedValue({});
  rawIntakeApi.updateRawIntake.mockResolvedValue({});
  rawIntakeApi.deleteRawIntake.mockResolvedValue(undefined);
  batchApi.getAllBatches.mockResolvedValue([{ batchId: 'B-001' }, { batchId: 'B-002' }]);
  siteApi.getFarms.mockResolvedValue(FARMS);
  siteApi.getFields.mockResolvedValue(FIELDS);
  varietyApi.getVarieties.mockResolvedValue(VARIETIES.map((item) => ({ ...item })));
});

describe('RawIntakeList', () => {
  it('renders intakes with source, quantity and grade', async () => {
    render(<RawIntakeList />, { wrapper: MemoryRouter });

    // The loading state is a skeleton table: wait for the rows before reading the table.
    await screen.findByText('RI-1');
    const table = screen.getByRole('table');
    expect(within(table).getByText('RI-1')).toBeTruthy();
    expect(within(table).getByText('RI-2')).toBeTruthy();
    expect(within(table).getByText('520.00 kg')).toBeTruthy();
    expect(within(table).getByText('480.50 kg')).toBeTruthy();
    expect(within(table).getByText('Farm A / Block A')).toBeTruthy();
    expect(within(table).getByText('Grade A')).toBeTruthy();
    expect(within(table).getByText('Grade B')).toBeTruthy();
  });

  it('filters by batch and grade', async () => {
    render(<RawIntakeList />, { wrapper: MemoryRouter });
    await screen.findByText('RI-1');

    fireEvent.change(screen.getByLabelText('Filter by batch'), { target: { value: 'B-002' } });
    expect(screen.queryByText('RI-1')).toBeNull();
    expect(screen.getByText('RI-2')).toBeTruthy();

    fireEvent.change(screen.getByLabelText('Filter by batch'), { target: { value: 'all' } });
    fireEvent.change(screen.getByLabelText('Filter by grade'), { target: { value: 'A' } });
    expect(screen.getByText('RI-1')).toBeTruthy();
    expect(screen.queryByText('RI-2')).toBeNull();
  });

  it('creates an intake through the API and reloads the list', async () => {
    render(<RawIntakeList />, { wrapper: MemoryRouter });
    await screen.findByText('RI-1');

    fireEvent.click(screen.getByRole('button', { name: /New Raw Intake/i }));
    const dialog = screen.getByRole('dialog');

    fireEvent.change(within(dialog).getByLabelText('Intake ID'), { target: { value: 'RI-3' } });
    fireEvent.change(within(dialog).getByLabelText('Batch'), { target: { value: 'B-002' } });
    await within(dialog).findByRole('option', { name: 'Farm C' });
    fireEvent.change(within(dialog).getByLabelText(/Source Farm/), { target: { value: '2' } });
    // Only the coded fields of the chosen farm are offered.
    const block = within(dialog).getByLabelText(/Source Block/);
    expect(within(block).getByRole('option', { name: 'C1 · North field' })).toBeTruthy();
    expect(within(block).queryByRole('option', { name: /Block A/ })).toBeNull();
    expect(within(block).queryByRole('option', { name: /without code/ })).toBeNull();
    fireEvent.change(block, { target: { value: 'C1' } });
    fireEvent.change(within(dialog).getByLabelText('Intake Date'), {
      target: { value: '2026-11-09' },
    });
    fireEvent.change(within(dialog).getByLabelText('Quantity (kg)'), {
      target: { value: '150.25' },
    });
    await within(dialog).findByRole('option', { name: 'Tommy Atkins' });
    fireEvent.change(within(dialog).getByLabelText(/^Variety/), { target: { value: 'TOMMY' } });
    fireEvent.change(within(dialog).getByLabelText('Grade'), { target: { value: 'C' } });
    await within(dialog).findByRole('option', { name: 'Issa' });
    fireEvent.change(within(dialog).getByLabelText('Intake Operator'), {
      target: { value: '3' },
    });

    fireEvent.click(within(dialog).getByRole('button', { name: 'Create' }));

    await waitFor(() =>
      expect(rawIntakeApi.createRawIntake).toHaveBeenCalledWith({
        intakeId: 'RI-3',
        batchId: 'B-002',
        sourceFarm: '2',
        sourceBlock: 'C1',
        intakeDate: '2026-11-09',
        receivedQuantityKg: 150.25,
        receivedVariety: 'TOMMY',
        receivedGrade: 'C',
        intakeOperatorPersonId: 3,
      }),
    );
    await waitFor(() => expect(rawIntakeApi.getAllRawIntakes).toHaveBeenCalledTimes(2));
  });

  it('filters by a variety of the plants catalogue', async () => {
    render(<RawIntakeList />, { wrapper: MemoryRouter });
    await screen.findByText('RI-1');
    await screen.findByRole('option', { name: 'Kent' });

    fireEvent.change(screen.getByLabelText('Filter by variety'), { target: { value: 'KENT' } });
    expect(screen.queryByText('RI-1')).toBeNull();
    expect(screen.getByText('RI-2')).toBeTruthy();
  });

  it('picks the variety in the plants catalogue and requires one', async () => {
    render(<RawIntakeList />, { wrapper: MemoryRouter });
    await screen.findByText('RI-1');

    fireEvent.click(screen.getByRole('button', { name: /New Raw Intake/i }));
    const dialog = screen.getByRole('dialog');
    const variety = within(dialog).getByLabelText(/^Variety/);
    await within(dialog).findByRole('option', { name: 'Amelie' });
    expect(within(variety).getAllByRole('option').map((option) => option.value)).toEqual([
      '',
      'AMELIE',
      'KEITT',
      'KENT',
      'TOMMY',
    ]);

    fireEvent.change(within(dialog).getByLabelText('Intake ID'), { target: { value: 'RI-3' } });
    fireEvent.change(within(dialog).getByLabelText('Batch'), { target: { value: 'B-001' } });
    await within(dialog).findByRole('option', { name: 'Farm C' });
    fireEvent.change(within(dialog).getByLabelText(/Source Farm/), { target: { value: '2' } });
    fireEvent.change(within(dialog).getByLabelText(/Source Block/), { target: { value: 'C1' } });
    fireEvent.change(within(dialog).getByLabelText('Quantity (kg)'), { target: { value: '10' } });
    fireEvent.submit(dialog.querySelector('form'));

    expect(screen.getByText('Variety is required')).toBeTruthy();
    expect(rawIntakeApi.createRawIntake).not.toHaveBeenCalled();
  });

  it('sends the user to plants when the variety catalogue is empty', async () => {
    varietyApi.getVarieties.mockResolvedValue([]);
    render(<RawIntakeList />, { wrapper: MemoryRouter });
    await screen.findByText('RI-1');

    fireEvent.click(screen.getByRole('button', { name: /New Raw Intake/i }));
    const dialog = screen.getByRole('dialog');

    const link = await within(dialog).findByRole('link');
    expect(link.getAttribute('href')).toBe('/plants/harvest-maturity?create=variety');
    expect(within(dialog).getByLabelText(/^Variety/).disabled).toBe(true);
  });

  it('blocks creation when required fields are missing', async () => {
    render(<RawIntakeList />, { wrapper: MemoryRouter });
    await screen.findByText('RI-1');

    fireEvent.click(screen.getByRole('button', { name: /New Raw Intake/i }));
    fireEvent.click(within(screen.getByRole('dialog')).getByRole('button', { name: 'Create' }));

    expect(screen.getByText('Intake ID is required')).toBeTruthy();
    expect(rawIntakeApi.createRawIntake).not.toHaveBeenCalled();
  });

  it('rejects a non-positive received quantity', async () => {
    render(<RawIntakeList />, { wrapper: MemoryRouter });
    await screen.findByText('RI-1');

    fireEvent.click(screen.getByRole('button', { name: /New Raw Intake/i }));
    const dialog = screen.getByRole('dialog');

    fireEvent.change(within(dialog).getByLabelText('Intake ID'), { target: { value: 'RI-3' } });
    fireEvent.change(within(dialog).getByLabelText('Batch'), { target: { value: 'B-001' } });
    await within(dialog).findByRole('option', { name: 'Farm C' });
    fireEvent.change(within(dialog).getByLabelText(/Source Farm/), { target: { value: '2' } });
    fireEvent.change(within(dialog).getByLabelText(/Source Block/), { target: { value: 'C1' } });
    fireEvent.change(within(dialog).getByLabelText('Quantity (kg)'), { target: { value: '0' } });
    // jsdom enforces the native `min` constraint on click, so submit directly to
    // exercise the JavaScript validation backstop.
    fireEvent.submit(dialog.querySelector('form'));

    expect(screen.getByText('Received quantity must be greater than 0')).toBeTruthy();
    expect(rawIntakeApi.createRawIntake).not.toHaveBeenCalled();
  });

  it('edits an intake, keeping identity fields read-only', async () => {
    render(<RawIntakeList />, { wrapper: MemoryRouter });
    await screen.findByText('RI-1');

    const row = screen.getByText('RI-1').closest('tr');
    fireEvent.click(within(row).getByRole('button', { name: 'Edit' }));

    const dialog = screen.getByRole('dialog');
    expect(within(dialog).getByLabelText('Intake ID').disabled).toBe(true);
    expect(within(dialog).getByLabelText('Batch').disabled).toBe(true);
    // The saved block code gives back its farm in the pickers.
    await waitFor(() => expect(within(dialog).getByLabelText(/Source Farm/).value).toBe('1'));
    expect(within(dialog).getByLabelText(/Source Block/).value).toBe('BLOCK A');

    fireEvent.change(within(dialog).getByLabelText('Quantity (kg)'), {
      target: { value: '530' },
    });
    fireEvent.click(within(dialog).getByRole('button', { name: 'Save' }));

    await waitFor(() =>
      expect(rawIntakeApi.updateRawIntake).toHaveBeenCalledWith(
        'RI-1',
        expect.objectContaining({
          sourceFarm: '1',
          sourceBlock: 'BLOCK A',
          intakeDate: '2026-10-01',
          receivedQuantityKg: 530,
          receivedVariety: 'KEITT',
          receivedGrade: 'A',
          intakeOperatorPersonId: 5,
        }),
      ),
    );
    expect(rawIntakeApi.updateRawIntake.mock.calls[0][1]).not.toHaveProperty('intakeId');
    expect(rawIntakeApi.updateRawIntake.mock.calls[0][1]).not.toHaveProperty('batchId');
  });

  it('clears the block when another farm is chosen', async () => {
    render(<RawIntakeList />, { wrapper: MemoryRouter });
    await screen.findByText('RI-1');

    fireEvent.click(screen.getByRole('button', { name: /New Raw Intake/i }));
    const dialog = screen.getByRole('dialog');
    await within(dialog).findByRole('option', { name: 'Farm A' });
    expect(within(dialog).getByLabelText(/Source Block/).disabled).toBe(true);
    expect(within(dialog).getByText('Choose the farm first.')).toBeTruthy();

    fireEvent.change(within(dialog).getByLabelText(/Source Farm/), { target: { value: '1' } });
    fireEvent.change(within(dialog).getByLabelText(/Source Block/), { target: { value: 'BLOCK A' } });
    expect(within(dialog).getByLabelText(/Source Block/).value).toBe('BLOCK A');

    fireEvent.change(within(dialog).getByLabelText(/Source Farm/), { target: { value: '2' } });
    expect(within(dialog).getByLabelText(/Source Block/).value).toBe('');
  });

  it('sends to the farms screen when the farm has no coded field', async () => {
    siteApi.getFields.mockResolvedValue([{ id: 12, farmId: 2, code: null, name: 'Field without code' }]);
    render(<RawIntakeList />, { wrapper: MemoryRouter });
    await screen.findByText('RI-1');

    fireEvent.click(screen.getByRole('button', { name: /New Raw Intake/i }));
    const dialog = screen.getByRole('dialog');
    await within(dialog).findByRole('option', { name: 'Farm C' });
    fireEvent.change(within(dialog).getByLabelText(/Source Farm/), { target: { value: '2' } });

    const link = within(dialog).getByRole('link');
    expect(link.getAttribute('href')).toBe('/watersupply/farms?create=field');
  });

  it('deletes an intake after confirmation', async () => {
    render(<RawIntakeList />, { wrapper: MemoryRouter });
    await screen.findByText('RI-1');

    const row = screen.getByText('RI-1').closest('tr');
    fireEvent.click(within(row).getByRole('button', { name: 'Delete' }));

    const dialog = screen.getByRole('dialog');
    expect(within(dialog).getByText(/Delete intake RI-1/)).toBeTruthy();
    fireEvent.click(within(dialog).getByRole('button', { name: 'Delete' }));

    await waitFor(() => expect(rawIntakeApi.deleteRawIntake).toHaveBeenCalledWith('RI-1'));
    await waitFor(() => expect(rawIntakeApi.getAllRawIntakes).toHaveBeenCalledTimes(2));
  });

  it('shows an error state and retries the load', async () => {
    rawIntakeApi.getAllRawIntakes.mockRejectedValueOnce(new Error('Network down'));

    render(<RawIntakeList />, { wrapper: MemoryRouter });

    expect(await screen.findByText('Network down')).toBeTruthy();

    fireEvent.click(screen.getByRole('button', { name: /Try again/i }));

    expect(await screen.findByText('RI-1')).toBeTruthy();
  });

  it('opens the new raw intake dialog from a create link and removes the link on close', async () => {
    render(
      <MemoryRouter initialEntries={['/product-transformation/raw-intake?create=1']}>
        <RawIntakeList />
        <LocationProbe />
      </MemoryRouter>,
    );
    const dialog = await screen.findByRole('dialog', { name: 'New Raw Intake' });

    fireEvent.click(within(dialog).getByRole('button', { name: 'Cancel' }));
    await waitFor(() => expect(screen.queryByRole('dialog')).toBeNull());
    expect(screen.getByTestId('location').textContent).toBe('/product-transformation/raw-intake');
  });

  it('hides the write actions from a product transformation reader', async () => {
    const reader = {
      enabled: true,
      user: { globalRole: 'MEMBER', moduleAccess: { producttransformation: { role: 'VIEWER', writes: false } } },
    };
    render(
      <AccessContext.Provider value={reader}>
        <MemoryRouter>
          <RawIntakeList />
        </MemoryRouter>
      </AccessContext.Provider>,
    );

    await screen.findByText('RI-1');
    expect(screen.queryByRole('button', { name: 'New Raw Intake' })).toBeNull();
    expect(screen.queryByRole('button', { name: 'Edit' })).toBeNull();
    expect(screen.queryByRole('button', { name: 'Delete' })).toBeNull();
  });
});
