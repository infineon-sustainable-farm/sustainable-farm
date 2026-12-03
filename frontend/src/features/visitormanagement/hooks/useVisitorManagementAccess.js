import { useAccess } from "../../../shared/auth/useAccess";
import { GUIDE, MANAGER, RECEPTION, VM_MODULE } from "../access";

/**
 * What the signed-in user may do in Visitor Management (issue #117). The backend stays the judge:
 * these flags only hide what its routes would refuse.
 *
 * - `isGuide`: sees only the slots it leads, their registrations and briefings;
 * - `canOperate`: RECEPTION or MANAGER, runs slots, registrations, visitors, bookings, feedback;
 * - `canManage`: MANAGER, runs the staff, the programme, the activities and the events.
 *
 * A platform admin, or the application without the identity module, may do everything.
 */
export function useVisitorManagementAccess() {
    const access = useAccess(VM_MODULE);
    const canManage = access.hasRole(MANAGER);
    const canOperate = canManage || access.hasRole(RECEPTION);
    return {
        ...access,
        isGuide: !canOperate && access.hasRole(GUIDE),
        canOperate,
        canManage,
    };
}
