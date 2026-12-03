package com.infineonbit.sustainablefarm.modules.visitormanagement.config;

import com.infineonbit.sustainablefarm.core.security.ModuleRoleCatalog;
import com.infineonbit.sustainablefarm.core.security.PublicEndpoint;
import com.infineonbit.sustainablefarm.core.security.RequiresModuleRole;
import com.infineonbit.sustainablefarm.modules.visitormanagement.controller.BookingController;
import com.infineonbit.sustainablefarm.modules.visitormanagement.controller.BriefingController;
import com.infineonbit.sustainablefarm.modules.visitormanagement.controller.DashboardController;
import com.infineonbit.sustainablefarm.modules.visitormanagement.controller.EducationalProgramController;
import com.infineonbit.sustainablefarm.modules.visitormanagement.controller.EventController;
import com.infineonbit.sustainablefarm.modules.visitormanagement.controller.FeedbackController;
import com.infineonbit.sustainablefarm.modules.visitormanagement.controller.RegistrationController;
import com.infineonbit.sustainablefarm.modules.visitormanagement.controller.StaffController;
import com.infineonbit.sustainablefarm.modules.visitormanagement.controller.TimeSlotController;
import com.infineonbit.sustainablefarm.modules.visitormanagement.controller.VisitorController;
import org.junit.jupiter.api.Test;
import org.springframework.core.annotation.AnnotatedElementUtils;
import org.springframework.web.bind.annotation.RequestMapping;

import java.lang.reflect.Method;
import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;

import static com.infineonbit.sustainablefarm.modules.visitormanagement.config.VisitorManagementRoleCatalog.GUIDE;
import static com.infineonbit.sustainablefarm.modules.visitormanagement.config.VisitorManagementRoleCatalog.MANAGER;
import static com.infineonbit.sustainablefarm.modules.visitormanagement.config.VisitorManagementRoleCatalog.RECEPTION;
import static org.assertj.core.api.Assertions.assertThat;

/**
 * The rights matrix of the access specification (issue #117), read on the annotations of the real
 * controllers: every route names its roles, and the sensitive ones name exactly those of the
 * matrix. A route added later without roles fails here.
 */
class VisitorManagementRolesTest {

    private static final List<Class<?>> CONTROLLERS = List.of(BookingController.class, BriefingController.class,
            DashboardController.class, EducationalProgramController.class, EventController.class,
            FeedbackController.class, RegistrationController.class, StaffController.class, TimeSlotController.class,
            VisitorController.class);

    private static List<Method> routes(Class<?> controller) {
        return Arrays.stream(controller.getDeclaredMethods())
                .filter(m -> AnnotatedElementUtils.hasAnnotation(m, RequestMapping.class))
                .toList();
    }

    private static Set<String> rolesOf(Class<?> controller, String methodName) {
        Method method = routes(controller).stream().filter(m -> m.getName().equals(methodName)).findFirst()
                .orElseThrow(() -> new AssertionError(controller.getSimpleName() + "." + methodName + " not found"));
        RequiresModuleRole required = method.getAnnotation(RequiresModuleRole.class);
        assertThat(required).as(controller.getSimpleName() + "." + methodName).isNotNull();
        assertThat(required.module()).isEqualTo(VisitorManagementRoleCatalog.MODULE);
        return new TreeSet<>(Arrays.asList(required.value()));
    }

    @Test
    void theCatalogOffersGuideReceptionAndManager() {
        ModuleRoleCatalog catalog = new VisitorManagementRoleCatalog().visitormanagementModuleRoleCatalog();
        assertThat(catalog.roles()).extracting("code").containsExactly(GUIDE, RECEPTION, MANAGER);
    }

    @Test
    void everyRouteNamesItsRoles_andOnlyTheTabletSurveyIsPublic() {
        for (Class<?> controller : CONTROLLERS) {
            for (Method route : routes(controller)) {
                boolean isPublic = route.isAnnotationPresent(PublicEndpoint.class);
                boolean hasRoles = route.isAnnotationPresent(RequiresModuleRole.class);
                assertThat(isPublic || hasRoles).as(controller.getSimpleName() + "." + route.getName()).isTrue();
                if (isPublic) {
                    assertThat(controller.getSimpleName() + "." + route.getName())
                            .isEqualTo("FeedbackController.submitOnSite");
                }
            }
        }
    }

    @Test
    void theStaffIsForTheManagerOnly() {
        for (Method route : routes(StaffController.class)) {
            assertThat(rolesOf(StaffController.class, route.getName())).containsExactly(MANAGER);
        }
    }

    @Test
    void theProgrammeTheEventsAndTheActivitiesAreManagedByTheManager() {
        assertThat(rolesOf(EducationalProgramController.class, "stops")).containsExactlyInAnyOrder(GUIDE, RECEPTION, MANAGER);
        assertThat(rolesOf(EventController.class, "create")).containsExactly(MANAGER);
        assertThat(rolesOf(EventController.class, "publish")).containsExactly(MANAGER);
        assertThat(rolesOf(EventController.class, "register")).containsExactlyInAnyOrder(RECEPTION, MANAGER);
        assertThat(rolesOf(BookingController.class, "createActivity")).containsExactly(MANAGER);
    }

    @Test
    void aGuideNeitherReachesTheDirectoryNorTheBookingsNorTheFeedback() {
        for (Class<?> controller : List.of(VisitorController.class, BookingController.class, FeedbackController.class)) {
            for (Method route : routes(controller)) {
                if (route.isAnnotationPresent(PublicEndpoint.class)) {
                    continue;
                }
                assertThat(rolesOf(controller, route.getName())).as(controller.getSimpleName() + "." + route.getName())
                        .doesNotContain(GUIDE);
            }
        }
    }

    @Test
    void aGuideReadsItsSlotsAndDeliversItsBriefings_butChangesNoSlot() {
        assertThat(rolesOf(TimeSlotController.class, "list")).contains(GUIDE);
        assertThat(rolesOf(TimeSlotController.class, "create")).containsExactlyInAnyOrder(RECEPTION, MANAGER);
        assertThat(rolesOf(RegistrationController.class, "approve")).containsExactlyInAnyOrder(RECEPTION, MANAGER);
        assertThat(rolesOf(BriefingController.class, "deliver")).containsExactlyInAnyOrder(GUIDE, RECEPTION, MANAGER);
    }
}
