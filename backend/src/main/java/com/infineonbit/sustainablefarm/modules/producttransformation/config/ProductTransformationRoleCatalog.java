package com.infineonbit.sustainablefarm.modules.producttransformation.config;

import com.infineonbit.sustainablefarm.core.security.ModuleRole;
import com.infineonbit.sustainablefarm.core.security.ModuleRoleCatalog;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * The roles this module offers (ADR 0005), granted in the Administration screen. A person holds
 * one of them per module, from the weakest to the strongest:
 *
 * <ul>
 *   <li>{@code VIEWER} reads the module and its dashboard;</li>
 *   <li>{@code OPERATOR} records washing, drying and packaging;</li>
 *   <li>{@code QC_INSPECTOR} records quality checkpoints;</li>
 *   <li>{@code AUDITOR} records HACCP compliance audits;</li>
 *   <li>{@code SUPERVISOR} does everything, batches and equipment included.</li>
 * </ul>
 *
 * <p>The role guards the route; the operator role of the person ({@code Operator.Role}: WASHER,
 * DRYER, ...) still guards the data of each stage. The stage controllers name the roles they
 * accept with {@code @RequiresModuleRole}; every other write needs the supervisor role.</p>
 */
@Configuration
public class ProductTransformationRoleCatalog {

    public static final String MODULE = "producttransformation";

    public static final String VIEWER = ModuleRoleCatalog.VIEWER;
    public static final String OPERATOR = "OPERATOR";
    public static final String QC_INSPECTOR = "QC_INSPECTOR";
    public static final String AUDITOR = "AUDITOR";
    public static final String SUPERVISOR = "SUPERVISOR";

    @Bean
    ModuleRoleCatalog producttransformationModuleRoleCatalog() {
        return ModuleRoleCatalog.of(MODULE,
                ModuleRole.reader(VIEWER, "Read the batches, records and dashboard of product transformation"),
                ModuleRole.writer(OPERATOR, "Record washing, drying and packaging"),
                ModuleRole.writer(QC_INSPECTOR, "Record quality control checkpoints"),
                ModuleRole.writer(AUDITOR, "Record HACCP compliance audits"),
                ModuleRole.writer(SUPERVISOR, "Manage batches, equipment, operators and every stage record"));
    }
}
