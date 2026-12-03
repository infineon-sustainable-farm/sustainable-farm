/**
 * Product Transformation - Operators (read-only)
 *
 * The drying, quality, compliance and packaging screens pick an operator, but the module had no
 * screen to see them. This is a consultation view on purpose: an operator is a person of the
 * Staff directory with a process role and certifications; people are created on the Staff screen
 * of Visitor management, not here.
 *
 * @author Abdoul Ben Fatao SANON
 * @version 2.0.0
 */

import { useCallback, useEffect, useMemo, useState } from 'react';
import { useTranslation } from 'react-i18next';
import { Search } from 'lucide-react';
import { operatorApi } from '../api/operatorApi';
import { EmptyState, ErrorState, Field, Input, PageHeader, Select, StatusBadge, Table } from '../../../shared/ui';
import { formatEnumLabel } from '../../../shared/utils/formatEnumLabel';
import { formatIsoDate, notAvailable } from '../utils/format';
import FilterBar from './FilterBar';

const EMPTY_FILTERS = { role: 'all', status: 'all', search: '' };
const STATUS_TONES = { ACTIVE: 'success', INACTIVE: 'neutral' };

function OperatorFilters({ filters, roles, count, onChange }) {
  const { t } = useTranslation('producttransformation');
  const update = (key) => (event) => onChange(key, event.target.value);
  return (
    <FilterBar count={t('operators.count', { count })}>
      <Field label={t('operators.role')}>
        <Select aria-label={t('operators.filterByRole')} value={filters.role} onChange={update('role')}>
          <option value="all">{t('operators.allRoles')}</option>
          {roles.map((role) => (
            <option key={role} value={role}>
              {formatEnumLabel(role)}
            </option>
          ))}
        </Select>
      </Field>
      <Field label={t('operators.status')}>
        <Select aria-label={t('operators.filterByStatus')} value={filters.status} onChange={update('status')}>
          <option value="all">{t('operators.allStatuses')}</option>
          <option value="ACTIVE">{t('operators.active')}</option>
          <option value="INACTIVE">{t('operators.inactive')}</option>
        </Select>
      </Field>
      <Field label={t('operators.search')}>
        <div className="relative">
          <Search size={16} aria-hidden="true" className="absolute top-1/2 left-3 -translate-y-1/2 text-text-muted" />
          <Input
            type="search"
            className="pl-9"
            aria-label={t('operators.searchOperators')}
            placeholder={t('operators.searchPlaceholder')}
            value={filters.search}
            onChange={update('search')}
          />
        </div>
      </Field>
    </FilterBar>
  );
}

const OperatorList = () => {
  const { t } = useTranslation('producttransformation');
  const [operators, setOperators] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState(null);
  const [filters, setFilters] = useState(EMPTY_FILTERS);

  const load = useCallback(async () => {
    setLoading(true);
    setError(null);
    try {
      const data = await operatorApi.getAllOperators();
      setOperators(Array.isArray(data) ? data : []);
    } catch (err) {
      setError(err);
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    const timeoutId = window.setTimeout(load, 0);
    return () => window.clearTimeout(timeoutId);
  }, [load]);

  // The roles come from the data, so the filter never drifts from the backend enum.
  const roles = useMemo(
    () => [...new Set(operators.map((operator) => operator.role).filter(Boolean))].sort(),
    [operators],
  );

  const filteredOperators = useMemo(() => {
    const search = filters.search.trim().toLowerCase();
    return operators
      .filter((operator) => {
        if (filters.role !== 'all' && operator.role !== filters.role) return false;
        if (filters.status !== 'all' && operator.activeStatus !== filters.status) return false;
        const text = `${operator.operatorId} ${operator.operatorName} ${operator.certifications || ''}`.toLowerCase();
        return !search || text.includes(search);
      })
      .sort((a, b) => String(a.operatorId).localeCompare(String(b.operatorId)));
  }, [operators, filters]);

  const columns = [
    { key: 'operatorId', header: t('operators.columns.operator'), className: 'whitespace-nowrap' },
    { key: 'operatorName', header: t('operators.columns.name'), className: 'whitespace-nowrap' },
    { key: 'role', header: t('operators.columns.role'), cell: (row) => (row.role ? formatEnumLabel(row.role) : notAvailable()) },
    { key: 'certifications', header: t('operators.columns.certifications'), cell: (row) => row.certifications || notAvailable() },
    {
      key: 'status',
      header: t('operators.columns.status'),
      cell: (row) => (
        <StatusBadge
          tone={STATUS_TONES[row.activeStatus] ?? 'neutral'}
          label={row.activeStatus === 'ACTIVE' ? t('operators.active') : t('operators.inactive')}
        />
      ),
    },
    {
      key: 'hireDate',
      header: t('operators.columns.hireDate'),
      className: 'whitespace-nowrap',
      cell: (row) => formatIsoDate(row.hireDate),
    },
  ];

  const renderContent = () => {
    if (loading) return <Table caption={t('operators.title')} columns={columns} rows={[]} loading />;
    if (error) return <ErrorState message={error?.message || t('operators.loadError')} onRetry={load} />;
    return (
      <>
        <OperatorFilters
          filters={filters}
          roles={roles}
          count={filteredOperators.length}
          onChange={(key, value) => setFilters((current) => ({ ...current, [key]: value }))}
        />
        {filteredOperators.length === 0 ? (
          <EmptyState message={operators.length === 0 ? t('operators.noOperator') : t('operators.noMatch')} />
        ) : (
          <Table
            caption={t('operators.title')}
            columns={columns}
            rows={filteredOperators}
            getRowKey={(row) => row.operatorId}
          />
        )}
      </>
    );
  };

  return (
    <div className="p-6">
      <PageHeader className="mb-6" title={t('operators.title')} subtitle={t('operators.subtitle')} />
      {renderContent()}
    </div>
  );
};

export default OperatorList;
