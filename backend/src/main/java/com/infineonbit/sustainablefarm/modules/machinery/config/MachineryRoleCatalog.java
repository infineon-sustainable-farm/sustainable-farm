package com.infineonbit.sustainablefarm.modules.machinery.config;

import com.infineonbit.sustainablefarm.core.security.ModuleRoleCatalog;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * The roles this module offers (ADR 0005), granted from the Staff screen. EDITOR changes the data
 * of the module; reading stays open to every signed-in user. Add finer roles here when the module
 * needs them, and protect the routes with {@code @RequiresModuleRole(module = "machinery")}.
 */
@Configuration
public class MachineryRoleCatalog {

    public static final String MODULE = "machinery";

    @Bean
    ModuleRoleCatalog machineryModuleRoleCatalog() {
        return ModuleRoleCatalog.editor(MODULE);
    }
}
