import { useAccess } from '../../../shared/auth/useAccess';

/** The roles Product Transformation offers (ADR 0005, issue #118). */
export const PT_OPERATOR = 'OPERATOR';
export const PT_QC_INSPECTOR = 'QC_INSPECTOR';
export const PT_AUDITOR = 'AUDITOR';
export const PT_SUPERVISOR = 'SUPERVISOR';

/**
 * What the signed-in user may do in Product Transformation. The backend stays the judge: these
 * flags only hide the buttons its routes would refuse.
 *
 * - `canRecord`: records washing, drying and packaging (`OPERATOR` or `SUPERVISOR`);
 * - `canInspect`: records quality checkpoints (`QC_INSPECTOR` or `SUPERVISOR`);
 * - `canAudit`: records HACCP compliance audits (`AUDITOR` or `SUPERVISOR`);
 * - `isSupervisor`: manages batches, equipment, operators, intake and harvests.
 *
 * A platform admin, or the application without the identity module, may do everything.
 */
export function useProductTransformationAccess() {
  const access = useAccess('producttransformation');
  return {
    ...access,
    canRecord: access.hasRole(PT_OPERATOR) || access.hasRole(PT_SUPERVISOR),
    canInspect: access.hasRole(PT_QC_INSPECTOR) || access.hasRole(PT_SUPERVISOR),
    canAudit: access.hasRole(PT_AUDITOR) || access.hasRole(PT_SUPERVISOR),
    isSupervisor: access.hasRole(PT_SUPERVISOR),
  };
}
