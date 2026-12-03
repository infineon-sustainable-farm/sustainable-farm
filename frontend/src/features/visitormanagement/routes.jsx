import {
    BookOpen,
    Briefcase,
    Calendar,
    LayoutDashboard,
    MessageSquare,
    PartyPopper,
    ShieldCheck,
    Ticket,
    UserPlus,
    Users,
} from "lucide-react";
import RequireModuleRole from "../../shared/auth/RequireModuleRole";
import { lazyScreen } from "../../shared/utils/lazyScreen";
import { EVERY_ROLE, MANAGEMENT, OPERATIONS, VM_MODULE } from "./access";

// Screens load on first visit, one chunk each.
const DashboardPage = lazyScreen(() => import("./components/Screens/DashboardPage"));
const SchedulingPage = lazyScreen(() => import("./components/Screens/SchedulingPage"));
const RegistrationPage = lazyScreen(() => import("./components/Screens/RegistrationPage"));
const VisitorsPage = lazyScreen(() => import("./components/Screens/VisitorsPage"));
const EducationPage = lazyScreen(() => import("./components/Screens/EducationPage"));
const SafetyPage = lazyScreen(() => import("./components/Screens/SafetyPage"));
const BookingPage = lazyScreen(() => import("./components/Screens/BookingPage"));
const FeedbackPage = lazyScreen(() => import("./components/Screens/FeedbackPage"));
const EventsPage = lazyScreen(() => import("./components/Screens/EventsPage"));
const StaffPage = lazyScreen(() => import("./components/Screens/StaffPage"));
const PublicSurveyPage = lazyScreen(() => import("./components/Screens/PublicSurveyPage"));

const HOME = "/visitormanagement";

/** A screen for some roles of the module only; the others reaching its URL see why not. */
const forRoles = (roles, element) => (
    <RequireModuleRole module={VM_MODULE} roles={roles} home={HOME}>
        {element}
    </RequireModuleRole>
);

// The screens render inside the application shell (app/AppLayout.jsx), see nav.shell below.
export default [
    {
        path: "visitormanagement",
        children: [
            { index: true, element: forRoles(EVERY_ROLE, <DashboardPage />) },
            { path: "scheduling", element: forRoles(EVERY_ROLE, <SchedulingPage />) },
            { path: "registration", element: forRoles(EVERY_ROLE, <RegistrationPage />) },
            { path: "visitors", element: forRoles(OPERATIONS, <VisitorsPage />) },
            { path: "education", element: forRoles(EVERY_ROLE, <EducationPage />) },
            { path: "safety", element: forRoles(EVERY_ROLE, <SafetyPage />) },
            { path: "booking", element: forRoles(OPERATIONS, <BookingPage />) },
            { path: "feedback", element: forRoles(OPERATIONS, <FeedbackPage />) },
            { path: "events", element: forRoles(EVERY_ROLE, <EventsPage />) },
            { path: "staff", element: forRoles(MANAGEMENT, <StaffPage />) },
        ],
    },
];

/**
 * Routes open without an account, outside the application shell: the visitor survey of the tablet
 * at the end of a tour (the only public route of the backend, POST /feedback/on-site).
 */
export const publicRoutes = [{ path: "visit-survey", element: <PublicSurveyPage /> }];

/**
 * Navigation of the module, read by the application shell (app/Sidebar.jsx) and the launcher
 * page (app/LauncherPage.jsx). Visitor management renders inside the shell.
 */
export const nav = {
    id: "visitormanagement",
    basePath: "/visitormanagement",
    icon: Users,
    nameKey: "visitormanagement:name",
    shell: true,
    items: [
        { to: "/visitormanagement", labelKey: "visitormanagement:nav.dashboard", icon: LayoutDashboard, end: true },
        { to: "/visitormanagement/scheduling", labelKey: "visitormanagement:nav.scheduling", icon: Calendar },
        { to: "/visitormanagement/registration", labelKey: "visitormanagement:nav.registration", icon: UserPlus },
        { to: "/visitormanagement/visitors", labelKey: "visitormanagement:nav.visitors", icon: Users, roles: OPERATIONS },
        { to: "/visitormanagement/education", labelKey: "visitormanagement:nav.education", icon: BookOpen },
        { to: "/visitormanagement/safety", labelKey: "visitormanagement:nav.safety", icon: ShieldCheck },
        { to: "/visitormanagement/booking", labelKey: "visitormanagement:nav.booking", icon: Ticket, roles: OPERATIONS },
        { to: "/visitormanagement/feedback", labelKey: "visitormanagement:nav.feedback", icon: MessageSquare, roles: OPERATIONS },
        { to: "/visitormanagement/events", labelKey: "visitormanagement:nav.events", icon: PartyPopper },
        { to: "/visitormanagement/staff", labelKey: "visitormanagement:nav.staff", icon: Briefcase, roles: MANAGEMENT },
    ],
};
