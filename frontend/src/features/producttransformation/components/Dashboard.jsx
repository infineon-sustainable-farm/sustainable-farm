/**
 * Product Transformation - Dashboard screen
 * Displays key metrics and statistics for Product Transformation.
 *
 * Data contract (backend /api/product-transformation/dashboard):
 *  - /kpis                : { harvestQuantity, activeBatches, productionOutput, qualityPassRate,
 *                            waterConsumption, energyConsumption, solarEnergyShare, equipmentUtilization,
 *                            gradeAPercentage, qualityTargetStatus, totalEnergyToday, productionEfficiency,
 *                            startDate, endDate, period, generatedAt }
 *  - /charts/harvest-trend      : [{ date, quantity }]
 *  - /charts/production-output  : [{ period, output }]
 *  - /charts/energy-breakdown   : [{ name, value }]
 *  - /charts/equipment-utilization : [{ equipment, utilization }]
 *  - /charts/quality-trend      : [{ date, passRate }]
 *
 * Three more charts are derived on the client from records the line already writes
 * (utils/dashboardMetrics.js): the grade split of the receptions (raw intakes), the batches per
 * stage (batches) and the processing performance per batch (wash and sort records, drying runs).
 * No figure is invented: an empty list shows the empty state of its chart.
 *
 * Harvest KPIs are fed by the Plants harvest events mirrored in Product Transformation.
 *
 * @author Abdoul Ben Fatao SANON
 * @version 2.0.0
 */

import { useCallback, useEffect, useState } from 'react';
import { useTranslation } from 'react-i18next';
import { Badge, Card, ErrorState, PageHeader, Skeleton } from '../../../shared/ui';
import { dashboardApi } from '../api/dashboardApi';
import { rawIntakeApi } from '../api/rawIntakeApi';
import { batchApi } from '../api/batchApi';
import { washSortApi } from '../api/washSortApi';
import { dryingApi } from '../api/dryingApi';
import {
  aggregateBatchStatus,
  aggregateGradeDistribution,
  aggregateProcessingPerformance,
  totalBatches,
} from '../utils/dashboardMetrics';
import DashboardCharts from './DashboardCharts';
import DashboardKpis from './DashboardKpis';

const SKELETON_TILES = [1, 2, 3, 4, 5, 6, 7, 8];

const loadDashboard = () =>
  Promise.allSettled([
    dashboardApi.getDashboardStats(),
    dashboardApi.getHarvestTrendData(),
    dashboardApi.getProductionOutputData(),
    dashboardApi.getEnergyBreakdownData(),
    dashboardApi.getEquipmentUtilizationData(),
    dashboardApi.getQualityTrendData(),
    rawIntakeApi.getAllRawIntakes(),
    batchApi.getAllBatches(),
    washSortApi.getAllWashSortRecords(),
    dryingApi.getAllDryingRuns(),
  ]);

const Dashboard = () => {
  const { t } = useTranslation('producttransformation');
  const [kpis, setKpis] = useState(null);
  const [charts, setCharts] = useState({
    harvestTrend: [],
    productionOutput: [],
    energyBreakdown: [],
    equipmentUtilization: [],
    qualityTrend: [],
    gradeDistribution: [],
    batchStatus: [],
    processingPerformance: [],
  });
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState(false);

  const applyResults = useCallback((results) => {
    const [
      kpiResult,
      harvestTrend,
      productionOutput,
      energyBreakdown,
      equipmentUtilization,
      qualityTrend,
      rawIntakes,
      batches,
      washRecords,
      dryingRuns,
    ] = results;

    if (kpiResult.status === 'fulfilled') {
      setKpis(kpiResult.value);
    } else {
      console.error('Failed to fetch dashboard KPIs:', kpiResult.reason);
      setError(true);
    }

    const valueOrEmpty = (result) => (result.status === 'fulfilled' && Array.isArray(result.value) ? result.value : []);

    setCharts({
      harvestTrend: valueOrEmpty(harvestTrend),
      productionOutput: valueOrEmpty(productionOutput),
      energyBreakdown: valueOrEmpty(energyBreakdown),
      equipmentUtilization: valueOrEmpty(equipmentUtilization),
      qualityTrend: valueOrEmpty(qualityTrend),
      gradeDistribution: aggregateGradeDistribution(valueOrEmpty(rawIntakes)),
      // No batch at all: the empty state, rather than a line of zeros.
      batchStatus: totalBatches(aggregateBatchStatus(valueOrEmpty(batches))) > 0
        ? aggregateBatchStatus(valueOrEmpty(batches))
        : [],
      processingPerformance: aggregateProcessingPerformance(valueOrEmpty(washRecords), valueOrEmpty(dryingRuns)),
    });

    setLoading(false);
  }, []);

  const fetchData = async () => {
    setLoading(true);
    setError(false);
    applyResults(await loadDashboard());
  };

  useEffect(() => {
    let active = true;
    loadDashboard().then((results) => {
      if (active) applyResults(results);
    });
    return () => {
      active = false;
    };
  }, [applyResults]);

  const title = t('dashboard.title');

  if (loading) {
    return (
      <div className="p-6">
        <PageHeader className="mb-4" title={title} />
        <div className="grid grid-cols-1 gap-6 md:grid-cols-2 lg:grid-cols-4">
          {SKELETON_TILES.map((tile) => (
            <Skeleton key={tile} radius="card" className="h-28" />
          ))}
        </div>
      </div>
    );
  }

  if (error) {
    return (
      <div className="p-6">
        <PageHeader className="mb-4" title={title} />
        <Card>
          <ErrorState message={t('dashboard.loadError')} onRetry={fetchData} />
        </Card>
      </div>
    );
  }

  const naShort = t('dashboard.naShort');

  return (
    <div className="p-6">
      <PageHeader
        className="mb-6"
        title={title}
        subtitle={t('dashboard.period', {
          period: kpis?.period ?? naShort,
          start: kpis?.startDate ?? '?',
          end: kpis?.endDate ?? '?',
        })}
        actions={
          <Badge tone="success" size="md">
            {t('dashboard.sourcePlants')}
          </Badge>
        }
      />

      <DashboardKpis kpis={kpis} />
      <DashboardCharts charts={charts} />
    </div>
  );
};

export default Dashboard;
