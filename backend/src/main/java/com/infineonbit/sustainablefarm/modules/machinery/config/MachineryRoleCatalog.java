package com.infineonbit.sustainablefarm.modules.machinery.config;

import com.infineonbit.sustainablefarm.core.security.ModuleRoleCatalog;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * The roles this module offers (ADR 0005), granted in the Administration screen: VIEWER reads the
 * module, EDITOR reads and writes it. Without one of them a user does not see the module. Mark a
 * read that another module shows with {@code @SharedRead}; add a finer role here and protect its
 * routes with {@code @RequiresModuleRole(module = "machinery")} when the module needs one.
 */
@Configuration
public class MachineryRoleCatalog {

    public static final String MODULE = "machinery";

    @Bean
    ModuleRoleCatalog machineryModuleRoleCatalog() {
        return ModuleRoleCatalog.standard(MODULE);
    }
}
