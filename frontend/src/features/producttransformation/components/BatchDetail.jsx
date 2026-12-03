/**
 * Product Transformation - batch traceability timeline
 *
 * Read-only page per batch, from reception to shipment. The data is assembled from the
 * batch-scoped endpoint of each step, so no new backend route is needed and the page always
 * reflects the records themselves. A step with no record reads "Not recorded yet", not an error:
 * a batch created five minutes ago legitimately has empty steps.
 *
 * @author Abdoul Ben Fatao SANON
 * @version 2.0.0
 */

import { useCallback, useEffect, useState } from 'react';
import { useTranslation } from 'react-i18next';
import { Link, useParams } from 'react-router-dom';
import { ArrowLeft } from 'lucide-react';
import { batchApi } from '../api/batchApi';
import { rawIntakeApi } from '../api/rawIntakeApi';
import { washSortApi } from '../api/washSortApi';
import { dryingApi } from '../api/dryingApi';
import { qcApi } from '../api/qcApi';
import { packagingApi } from '../api/packagingApi';
import { complianceApi } from '../api/complianceApi';
import { Card, ErrorState, PageHeader, Skeleton, StatusBadge } from '../../../shared/ui';
import { formatEnum, formatWeight, getStatusTone } from '../utils/format';
import { STATUS_CHAIN, buildSteps } from '../utils/batchTimeline';

// The reception endpoint answers 404 when the batch has no reception yet, while the other steps
// answer with an empty array. A missing reception is a timeline state, not a failure.
const getIntakesOrEmpty = (batchId) =>
  rawIntakeApi.getRawIntakesByBatch(batchId).catch((err) => {
    if (err?.status === 404) return null;
    throw err;
  });

function StepDetails({ details }) {
  return (
    <dl className="mt-2 flex flex-col gap-1">
      {details.map((detail, index) => (
        <div key={`${detail.label}-${index}`} className="flex flex-wrap items-baseline gap-x-2 text-sm">
          <dt className="text-text-muted">{detail.label}</dt>
          <dd className="text-text">
            {detail.tone ? <StatusBadge tone={detail.tone} label={detail.value} /> : detail.value}
          </dd>
        </div>
      ))}
    </dl>
  );
}

// Token classes of a status of the chain: the current one filled, the reached ones tinted.
const CHAIN_STYLES = {
  current: 'bg-primary text-on-primary',
  reached: 'bg-primary-tint text-primary',
  ahead: 'bg-surface-muted text-text-muted',
};

const chainState = (index, currentIndex) => {
  if (index === currentIndex) return 'current';
  return currentIndex >= 0 && index < currentIndex ? 'reached' : 'ahead';
};

/** The links of the chain, with their label and style, computed outside the markup. */
const chainItems = (current) => {
  const currentIndex = STATUS_CHAIN.indexOf(current);
  return STATUS_CHAIN.map((status, index) => ({
    status,
    index,
    isCurrent: index === currentIndex,
    label: formatEnum('batchStatus', status),
    style: CHAIN_STYLES[chainState(index, currentIndex)],
  }));
};

/** The status chain: the current status filled, the reached ones tinted, the others muted. */
function StatusChain({ current, label }) {
  const items = chainItems(current);
  return (
    <ol className="mt-4 flex flex-wrap items-center gap-2" aria-label={label}>
      {items.map((item) => (
        <li key={item.status} className="flex items-center gap-2">
          {item.index > 0 && (
            <span aria-hidden="true" className="text-text-muted">
              →
            </span>
          )}
          <span
            className={`rounded-pill px-2 py-0.5 text-xs font-medium ${item.style}`}
            aria-current={item.isCurrent ? 'step' : undefined}
          >
            {item.label}
          </span>
        </li>
      ))}
    </ol>
  );
}

const BatchDetail = () => {
  const { t } = useTranslation('producttransformation');
  const { batchId } = useParams();
  const [batch, setBatch] = useState(null);
  const [steps, setSteps] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState(null);

  const load = useCallback(async () => {
    setLoading(true);
    setError(null);
    try {
      const [batchData, intakes, washRecords, dryingRuns, qcCheckpoints, packagingRecords, complianceRecords] =
        await Promise.all([
          batchApi.getBatchById(batchId),
          getIntakesOrEmpty(batchId),
          washSortApi.getWashSortRecordsByBatch(batchId),
          dryingApi.getDryingRunsByBatch(batchId),
          qcApi.getQcCheckpointsByBatch(batchId),
          packagingApi.getPackagingRecordsByBatch(batchId),
          complianceApi.getComplianceRecordsByBatch(batchId),
        ]);
      setBatch(batchData);
      setSteps(
        buildSteps({ t, batch: batchData, intakes, washRecords, dryingRuns, qcCheckpoints, packagingRecords, complianceRecords }),
      );
    } catch (err) {
      setError(err);
    } finally {
      setLoading(false);
    }
  }, [batchId, t]);

  useEffect(() => {
    const timeoutId = window.setTimeout(load, 0);
    return () => window.clearTimeout(timeoutId);
  }, [load]);

  const backLink = (
    <Link to="/product-transformation/batches" className="inline-flex items-center gap-1 text-sm text-primary hover:underline">
      <ArrowLeft size={16} aria-hidden="true" />
      {t('batchDetail.backToBatches')}
    </Link>
  );

  if (loading) {
    return (
      <div className="flex flex-col gap-4 p-6">
        {backLink}
        <Skeleton radius="card" className="h-40" />
        <Skeleton radius="card" className="h-64" />
      </div>
    );
  }

  if (error) {
    return (
      <div className="flex flex-col gap-4 p-6">
        {backLink}
        <Card>
          <ErrorState message={t('batchDetail.loadError', { batchId })} onRetry={load} />
        </Card>
      </div>
    );
  }

  const currentStatus = batch?.currentStatus;
  const recordedSteps = steps.filter((step) => step.recorded).length;

  return (
    <div className="flex flex-col gap-6 p-6">
      {backLink}

      <Card>
        <PageHeader
          title={batch?.batchId || batchId}
          subtitle={[batch?.mangoVariety, formatWeight(batch?.harvestQuantityKg), batch?.farmId, batch?.blockId]
            .filter(Boolean)
            .join(' · ')}
          actions={
            <div className="flex flex-col items-end gap-1">
              <StatusBadge tone={getStatusTone(currentStatus)} label={formatEnum('batchStatus', currentStatus)} />
              <p className="text-xs text-text-muted">
                {t('batchDetail.stepsRecorded', { recorded: recordedSteps, total: steps.length })}
              </p>
            </div>
          }
        />
        <StatusChain current={currentStatus} label={t('batchDetail.statusChain')} />
      </Card>

      <ol className="relative flex flex-col gap-6 border-l-2 border-border-subtle pl-6" aria-label={t('batchDetail.timeline')}>
        {steps.map((step) => {
          const Icon = step.icon;
          return (
            <li key={step.key} className="relative">
              <span
                aria-hidden="true"
                className={`absolute top-1 -left-[33px] size-4 rounded-pill border-2 ${
                  step.recorded ? 'border-primary bg-primary' : 'border-border-input bg-surface-raised'
                }`}
              />
              <Card>
                <div className="flex flex-wrap items-baseline justify-between gap-2">
                  <h2 className="flex items-center gap-2 text-sm font-semibold text-text">
                    <Icon size={16} aria-hidden="true" className={step.recorded ? 'text-primary' : 'text-text-muted'} />
                    {step.title}
                  </h2>
                  <span className="text-xs text-text-muted">
                    {step.recorded ? step.date || t('batchDetail.dateNotSet') : t('batchDetail.notRecordedYet')}
                  </span>
                </div>
                {step.recorded ? (
                  <StepDetails details={step.details} />
                ) : (
                  <p className="mt-2 text-sm text-text-muted">{t('batchDetail.noRecord')}</p>
                )}
              </Card>
            </li>
          );
        })}
      </ol>
    </div>
  );
};

export default BatchDetail;
