package com.infineonbit.sustainablefarm.modules.farm.config;

import com.infineonbit.sustainablefarm.core.security.ModuleRoleCatalog;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * The roles of the farm referential (ADR 0004, ADR 0005): every signed-in user reads the farms,
 * fields and zones, which every module lists; EDITOR changes them (from the Farms screen of water
 * supply). Granted in the Administration screen, under the referentials.
 */
@Configuration
public class FarmRoleCatalog {

    public static final String MODULE = "farm";

    @Bean
    ModuleRoleCatalog farmModuleRoleCatalog() {
        return ModuleRoleCatalog.sharedReferential(MODULE);
    }
}
