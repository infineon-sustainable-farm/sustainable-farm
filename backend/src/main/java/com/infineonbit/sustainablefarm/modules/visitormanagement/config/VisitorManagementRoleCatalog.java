package com.infineonbit.sustainablefarm.modules.visitormanagement.config;

import com.infineonbit.sustainablefarm.core.security.ModuleRole;
import com.infineonbit.sustainablefarm.core.security.ModuleRoleCatalog;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * The roles this module offers (ADR 0005, issue #117), granted in the Administration screen. Every
 * route of the module names the roles it accepts with {@code @RequiresModuleRole}:
 *
 * <ul>
 *   <li>{@code GUIDE}: leads the tours; reads the dashboard, the programme and the events, and only
 *       the slots it guides, with their registrations and briefings, which it may deliver;</li>
 *   <li>{@code RECEPTION}: runs the day: slots, registrations, visitor directory, bookings,
 *       feedback and surveys, briefings, and the participants of the events;</li>
 *   <li>{@code MANAGER}: everything, including the staff, the programme (stops and workshops), the
 *       activities and the events.</li>
 * </ul>
 *
 * <p>The tablet survey at the end of a tour is the only route open without an account.</p>
 */
@Configuration
public class VisitorManagementRoleCatalog {

    public static final String MODULE = "visitormanagement";

    public static final String GUIDE = "GUIDE";
    public static final String RECEPTION = "RECEPTION";
    public static final String MANAGER = "MANAGER";

    @Bean
    ModuleRoleCatalog visitormanagementModuleRoleCatalog() {
        return ModuleRoleCatalog.of(MODULE,
                ModuleRole.writer(GUIDE, "Lead the tours: see the own slots, their visitors and briefings, and deliver the briefings"),
                ModuleRole.writer(RECEPTION, "Run the day: slots, registrations, visitors, bookings, feedback and briefings"),
                ModuleRole.writer(MANAGER, "Everything, including the staff, the programme, the activities and the events"));
    }
}
