/**
 * Product Transformation - batch timeline model
 *
 * Pure mapping from the batch-scoped API payloads to the seven traceability steps. Kept outside
 * the component so the mapping can be tested without rendering anything. Every text goes through
 * `t` (namespace producttransformation, keys batchDetail.*); a badge carries a tone of the kit
 * (StatusBadge), never a colour.
 *
 * @author Abdoul Ben Fatao SANON
 * @version 2.0.0
 */

import { CheckCircle, FileText, Flag, Flame, PackageCheck, Truck, Waves } from 'lucide-react';
import {
  formatDateTime,
  formatEnum,
  formatIsoDate,
  formatNumber,
  formatWeight,
  getComplianceTone,
  getQcResultTone,
  getStatusTone,
} from './format';

// The batch lifecycle, in order. REJECTED is deliberately outside the chain.
export const STATUS_CHAIN = ['CREATED', 'INTAKE', 'WASHING', 'DRYING', 'PACKAGING', 'COMPLETED', 'SHIPPED'];

// `/raw-intakes/batch/{id}` returns a single record while the other five batch endpoints return
// arrays: normalise both shapes here so the timeline does not have to care which module it reads.
const asArray = (value) => {
  if (Array.isArray(value)) return value;
  if (value && typeof value === 'object' && Object.keys(value).length > 0) return [value];
  return [];
};

const first = (list) => asArray(list)[0] ?? null;

const latestBy = (list, key) =>
  asArray(list).reduce((latest, item) => {
    if (!latest) return item;
    return new Date(item[key] ?? 0) >= new Date(latest[key] ?? 0) ? item : latest;
  }, null);

/**
 * The seven steps of a batch, from reception to its status.
 *
 * @param {object} data
 * @param {(key: string, options?: object) => string} data.t translation of the module namespace
 * @returns {Array<{ key: string, title: string, icon: import('react').ComponentType, recorded: boolean,
 *   date: string | null, details: Array<{ label: string, value: string, tone?: string }> }>}
 */
export const buildSteps = ({
  t,
  batch,
  intakes,
  washRecords,
  dryingRuns,
  qcCheckpoints,
  packagingRecords,
  complianceRecords,
}) => {
  const none = t('batchDetail.none');
  const field = (key, value) => ({ label: t(`batchDetail.fields.${key}`), value: value ?? none });
  const intake = first(intakes);
  const wash = first(washRecords);
  const drying = first(dryingRuns);
  const packaging = first(packagingRecords);
  const latestQc = latestBy(qcCheckpoints, 'checkpointTime');
  const latestCompliance = latestBy(complianceRecords, 'auditDate');

  const qcDetails = asArray(qcCheckpoints)
    .slice()
    .sort((a, b) => new Date(a.checkpointTime ?? 0) - new Date(b.checkpointTime ?? 0))
    .map((checkpoint) => ({
      label: `${formatEnum('qcStage', checkpoint.stage)} · ${formatDateTime(checkpoint.checkpointTime)}`,
      value: checkpoint.defectsCount
        ? t('batchDetail.values.resultWithDefects', {
            result: formatEnum('qcResult', checkpoint.result),
            count: checkpoint.defectsCount,
          })
        : formatEnum('qcResult', checkpoint.result),
      tone: getQcResultTone(checkpoint.result),
    }));

  const complianceDetails = asArray(complianceRecords).flatMap((record) => [
    {
      label: `${formatEnum('complianceType', record.complianceType)} · ${formatIsoDate(record.auditDate)}`,
      value: formatEnum('complianceResult', record.result),
      tone: getComplianceTone(record.result),
    },
    field('requirement', record.requirement),
    field('nextAudit', record.nextAuditDate ? formatIsoDate(record.nextAuditDate) : t('batchDetail.values.notScheduled')),
  ]);

  const statusIndex = STATUS_CHAIN.indexOf(batch?.currentStatus);
  const join = (...parts) => parts.filter(Boolean).join(' / ') || none;

  return [
    {
      key: 'intake',
      title: t('batchDetail.steps.intake'),
      icon: Truck,
      recorded: Boolean(intake),
      date: intake ? formatIsoDate(intake.intakeDate) : null,
      details: intake
        ? [
            field('received', formatWeight(intake.receivedQuantityKg)),
            field('grade', intake.receivedGrade ? t('enums.grade', { grade: intake.receivedGrade }) : null),
            field('variety', intake.receivedVariety),
            field('origin', join(intake.sourceFarm, intake.sourceBlock)),
            field('operator', intake.intakeOperator),
            ...(asArray(intakes).length > 1
              ? [field('receptions', t('batchDetail.values.records', { count: asArray(intakes).length }))]
              : []),
          ]
        : [],
    },
    {
      key: 'washing',
      title: t('batchDetail.steps.washing'),
      icon: Waves,
      recorded: Boolean(wash),
      date: wash ? formatDateTime(wash.startTime) : null,
      details: wash
        ? [
            field('input', formatWeight(wash.inputQuantityKg)),
            field(
              'output',
              wash.yieldPercentage != null
                ? t('batchDetail.values.outputWithYield', {
                    output: formatWeight(wash.outputQuantityKg),
                    yield: formatNumber(wash.yieldPercentage),
                  })
                : formatWeight(wash.outputQuantityKg),
            ),
            field('waste', formatWeight(wash.wasteQuantityKg)),
            field('water', t('batchDetail.values.liters', { value: formatNumber(wash.waterUsageLiters) })),
            field('equipment', wash.equipmentId),
          ]
        : [],
    },
    {
      key: 'drying',
      title: t('batchDetail.steps.drying'),
      icon: Flame,
      recorded: Boolean(drying),
      date: drying ? formatDateTime(drying.startTime) : null,
      details: drying
        ? [
            field(
              'moisture',
              t('batchDetail.values.moisture', {
                start: formatNumber(drying.startMoisturePct),
                end: formatNumber(drying.endMoisturePct),
              }),
            ),
            field(
              'temperature',
              t('batchDetail.values.temperature', {
                actual: formatNumber(drying.actualTemperatureC),
                target: formatNumber(drying.targetTemperatureC),
              }),
            ),
            field('energy', t('batchDetail.values.kwh', { value: formatNumber(drying.energyUsageKwh) })),
            field('duration', t('batchDetail.values.hours', { value: formatNumber(drying.durationHours) })),
            field('equipment', drying.equipmentId),
          ]
        : [],
    },
    {
      key: 'qc',
      title: t('batchDetail.steps.qc'),
      icon: CheckCircle,
      recorded: qcDetails.length > 0,
      date: latestQc ? formatDateTime(latestQc.checkpointTime) : null,
      details: qcDetails,
    },
    {
      key: 'packaging',
      title: t('batchDetail.steps.packaging'),
      icon: PackageCheck,
      recorded: Boolean(packaging),
      date: packaging ? formatIsoDate(packaging.packagingDate) : null,
      details: packaging
        ? [
            field('quantity', formatWeight(packaging.packageQuantityKg)),
            field('type', packaging.packageType ? formatEnum('packagingType', packaging.packageType) : null),
            field('lotCode', packaging.lotCode),
            field('exportReady', packaging.exportReady ? t('batchDetail.values.yes') : t('batchDetail.values.no')),
            field('equipment', packaging.equipmentId),
          ]
        : [],
    },
    {
      key: 'compliance',
      title: t('batchDetail.steps.compliance'),
      icon: FileText,
      recorded: complianceDetails.length > 0,
      date: latestCompliance ? formatIsoDate(latestCompliance.auditDate) : null,
      details: complianceDetails,
    },
    {
      key: 'status',
      title: t('batchDetail.steps.status'),
      icon: Flag,
      recorded: Boolean(batch),
      date: batch ? formatDateTime(batch.updatedAt) : null,
      details: batch
        ? [
            {
              ...field('currentStatus', formatEnum('batchStatus', batch.currentStatus)),
              tone: getStatusTone(batch.currentStatus),
            },
            field(
              'progress',
              statusIndex >= 0
                ? t('batchDetail.values.step', { step: statusIndex + 1, total: STATUS_CHAIN.length })
                : t('batchDetail.values.outsideChain'),
            ),
            field(
              'harvest',
              [formatIsoDate(batch.harvestDate), formatWeight(batch.harvestQuantityKg), batch.mangoVariety]
                .filter(Boolean)
                .join(' · '),
            ),
            field('location', join(batch.farmId, batch.blockId)),
          ]
        : [],
    },
  ];
};
