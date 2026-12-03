package com.infineonbit.sustainablefarm.modules.producttransformation.config;

import com.infineonbit.sustainablefarm.core.security.CurrentUser;
import com.infineonbit.sustainablefarm.core.security.CurrentUserProvider;
import com.infineonbit.sustainablefarm.core.security.ModuleRoleCatalog;
import com.infineonbit.sustainablefarm.core.security.ModuleRoleInterceptor;
import com.infineonbit.sustainablefarm.modules.producttransformation.batch.controller.BatchController;
import com.infineonbit.sustainablefarm.modules.producttransformation.batch.dto.request.BatchCreateRequest;
import com.infineonbit.sustainablefarm.modules.producttransformation.compliancerecord.controller.ComplianceRecordController;
import com.infineonbit.sustainablefarm.modules.producttransformation.compliancerecord.dto.request.ComplianceRecordCreateRequest;
import com.infineonbit.sustainablefarm.modules.producttransformation.equipment.controller.EquipmentController;
import com.infineonbit.sustainablefarm.modules.producttransformation.equipment.dto.request.EquipmentUpdateRequest;
import com.infineonbit.sustainablefarm.modules.producttransformation.integration.cropstorage.controller.CropStorageIntegrationController;
import com.infineonbit.sustainablefarm.modules.producttransformation.integration.cropstorage.dto.CropStorageEntryRequest;
import com.infineonbit.sustainablefarm.modules.producttransformation.operator.controller.OperatorController;
import com.infineonbit.sustainablefarm.modules.producttransformation.operator.dto.request.OperatorCreateRequest;
import com.infineonbit.sustainablefarm.modules.producttransformation.qccheckpoint.controller.QcCheckpointController;
import com.infineonbit.sustainablefarm.modules.producttransformation.qccheckpoint.dto.request.QcCheckpointCreateRequest;
import com.infineonbit.sustainablefarm.modules.producttransformation.washsortrecord.controller.WashSortRecordController;
import com.infineonbit.sustainablefarm.modules.producttransformation.washsortrecord.dto.request.WashSortRecordCreateRequest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.server.ResponseStatusException;

import java.util.Map;
import java.util.Optional;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * The product transformation roles per stage (issue #118): each stage records with its own role,
 * the supervisor manages the referentials and every stage, and the viewer only reads. The role of
 * the route is checked on the annotations of the real controllers, with the catalog the module
 * declares.
 */
class ProductTransformationRolesTest {

    private static final String MODULE = ProductTransformationRoleCatalog.MODULE;

    private static ModuleRoleCatalog catalog() {
        return new ProductTransformationRoleCatalog().producttransformationModuleRoleCatalog();
    }

    @SuppressWarnings("unchecked")
    private static ModuleRoleInterceptor interceptor(CurrentUserProvider provider) {
        ObjectProvider<CurrentUserProvider> users = mock(ObjectProvider.class);
        when(users.getIfAvailable()).thenReturn(provider);
        ObjectProvider<ModuleRoleCatalog> catalogs = mock(ObjectProvider.class);
        when(catalogs.orderedStream()).thenAnswer(invocation -> Stream.of(catalog()));
        return new ModuleRoleInterceptor(users, catalogs);
    }

    private static ModuleRoleInterceptor signedInWith(String role) {
        return interceptor(() -> Optional.of(new CurrentUser(1L, 2L, "Test", false, Map.of(MODULE, role))));
    }

    private static ModuleRoleInterceptor withNoRole() {
        return interceptor(() -> Optional.of(new CurrentUser(1L, 2L, "Test", false, Map.of())));
    }

    private static ModuleRoleInterceptor anonymous() {
        return interceptor(Optional::empty);
    }

    private static ModuleRoleInterceptor detached() {
        return interceptor(null);
    }

    private static boolean call(ModuleRoleInterceptor interceptor, String httpMethod,
            Class<?> controller, String method, Class<?>... parameters) throws Exception {
        HandlerMethod handler = new HandlerMethod(mock(controller),
                controller.getMethod(method, parameters));
        return interceptor.preHandle(new MockHttpServletRequest(httpMethod, "/api/product-transformation"),
                new MockHttpServletResponse(), handler);
    }

    private static void refused(ModuleRoleInterceptor interceptor, String httpMethod,
            Class<?> controller, String method, Class<?>... parameters) {
        assertThatThrownBy(() -> call(interceptor, httpMethod, controller, method, parameters))
                .isInstanceOf(ResponseStatusException.class)
                .hasMessageContaining("403");
    }

    private static void unauthenticated(ModuleRoleInterceptor interceptor, String httpMethod,
            Class<?> controller, String method, Class<?>... parameters) {
        assertThatThrownBy(() -> call(interceptor, httpMethod, controller, method, parameters))
                .isInstanceOf(ResponseStatusException.class)
                .hasMessageContaining("401");
    }

    private static void allowed(ModuleRoleInterceptor interceptor, String httpMethod,
            Class<?> controller, String method, Class<?>... parameters) throws Exception {
        assertThat(call(interceptor, httpMethod, controller, method, parameters)).isTrue();
    }

    @Test
    void anOperatorRecordsWashingDryingAndPackagingButNoOtherStage() throws Exception {
        ModuleRoleInterceptor operator = signedInWith(ProductTransformationRoleCatalog.OPERATOR);

        allowed(operator, "POST", WashSortRecordController.class, "createWashSortRecord",
                WashSortRecordCreateRequest.class);
        refused(operator, "POST", QcCheckpointController.class, "createQcCheckpoint",
                QcCheckpointCreateRequest.class);
        refused(operator, "POST", ComplianceRecordController.class, "createComplianceRecord",
                ComplianceRecordCreateRequest.class);
        refused(operator, "POST", BatchController.class, "createBatch", BatchCreateRequest.class);
    }

    @Test
    void aQcInspectorRecordsCheckpointsAndNothingElse() throws Exception {
        ModuleRoleInterceptor inspector = signedInWith(ProductTransformationRoleCatalog.QC_INSPECTOR);

        allowed(inspector, "POST", QcCheckpointController.class, "createQcCheckpoint",
                QcCheckpointCreateRequest.class);
        refused(inspector, "POST", WashSortRecordController.class, "createWashSortRecord",
                WashSortRecordCreateRequest.class);
        refused(inspector, "POST", ComplianceRecordController.class, "createComplianceRecord",
                ComplianceRecordCreateRequest.class);
    }

    @Test
    void anAuditorRecordsComplianceAuditsAndNothingElse() throws Exception {
        ModuleRoleInterceptor auditor = signedInWith(ProductTransformationRoleCatalog.AUDITOR);

        allowed(auditor, "POST", ComplianceRecordController.class, "createComplianceRecord",
                ComplianceRecordCreateRequest.class);
        refused(auditor, "POST", WashSortRecordController.class, "createWashSortRecord",
                WashSortRecordCreateRequest.class);
        refused(auditor, "POST", QcCheckpointController.class, "createQcCheckpoint",
                QcCheckpointCreateRequest.class);
    }

    @Test
    void theSupervisorManagesTheReferentialsAndEveryStage() throws Exception {
        ModuleRoleInterceptor supervisor = signedInWith(ProductTransformationRoleCatalog.SUPERVISOR);

        allowed(supervisor, "POST", BatchController.class, "createBatch", BatchCreateRequest.class);
        allowed(supervisor, "POST", OperatorController.class, "createOperator", OperatorCreateRequest.class);
        allowed(supervisor, "PUT", EquipmentController.class, "updateEquipment", String.class,
                EquipmentUpdateRequest.class);
        allowed(supervisor, "POST", WashSortRecordController.class, "createWashSortRecord",
                WashSortRecordCreateRequest.class);
        allowed(supervisor, "POST", QcCheckpointController.class, "createQcCheckpoint",
                QcCheckpointCreateRequest.class);
        allowed(supervisor, "POST", ComplianceRecordController.class, "createComplianceRecord",
                ComplianceRecordCreateRequest.class);
    }

    @Test
    void theViewerReadsTheModuleButWritesNothing() throws Exception {
        ModuleRoleInterceptor viewer = signedInWith(ProductTransformationRoleCatalog.VIEWER);

        allowed(viewer, "GET", WashSortRecordController.class, "getAllWashSortRecords");
        refused(viewer, "POST", WashSortRecordController.class, "createWashSortRecord",
                WashSortRecordCreateRequest.class);
    }

    @Test
    void aSignedInUserWithoutARoleReadsNothing() {
        refused(withNoRole(), "GET", WashSortRecordController.class, "getAllWashSortRecords");
    }

    @Test
    void anAnonymousRequestIsRefused() {
        unauthenticated(anonymous(), "POST", WashSortRecordController.class, "createWashSortRecord",
                WashSortRecordCreateRequest.class);
    }

    @Test
    void withoutIdentityEveryRouteIsOpen() throws Exception {
        allowed(detached(), "POST", WashSortRecordController.class, "createWashSortRecord",
                WashSortRecordCreateRequest.class);
        allowed(detached(), "POST", BatchController.class, "createBatch", BatchCreateRequest.class);
    }

    @Test
    void aStorageEntryAfterPackagingIsAnOperatorAction() throws Exception {
        allowed(signedInWith(ProductTransformationRoleCatalog.OPERATOR), "POST",
                CropStorageIntegrationController.class, "createStorageEntry",
                CropStorageEntryRequest.class);
        refused(signedInWith(ProductTransformationRoleCatalog.AUDITOR), "POST",
                CropStorageIntegrationController.class, "createStorageEntry",
                CropStorageEntryRequest.class);
    }
}
