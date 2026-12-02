package com.infineonbit.sustainablefarm.modules.energysupply.config;

import com.infineonbit.sustainablefarm.core.security.ModuleRoleCatalog;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * The roles this module offers (ADR 0005), granted in the Administration screen: VIEWER reads the
 * module, EDITOR reads and writes it. Without one of them a user does not see the module. Mark a
 * read that another module shows with {@code @SharedRead}; add a finer role here and protect its
 * routes with {@code @RequiresModuleRole(module = "energysupply")} when the module needs one.
 */
@Configuration
public class EnergySupplyRoleCatalog {

    public static final String MODULE = "energysupply";

    @Bean
    ModuleRoleCatalog energysupplyModuleRoleCatalog() {
        return ModuleRoleCatalog.standard(MODULE);
    }
}
