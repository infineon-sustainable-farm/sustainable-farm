/**
 * The roles of Visitor Management (ADR 0005, issue #117), as the backend catalog declares them
 * (VisitorManagementRoleCatalog). The backend checks every route; these lists only decide what the
 * screens show.
 */
export const VM_MODULE = "visitormanagement";
export const GUIDE = "GUIDE";
export const RECEPTION = "RECEPTION";
export const MANAGER = "MANAGER";

/** Every role of the module: the screens a guide also opens. */
export const EVERY_ROLE = [GUIDE, RECEPTION, MANAGER];
/** The day-to-day operations: slots, registrations, visitors, bookings, feedback. */
export const OPERATIONS = [RECEPTION, MANAGER];
/** Supervision: staff, programme, activities, events. */
export const MANAGEMENT = [MANAGER];
