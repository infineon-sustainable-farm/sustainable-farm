package com.infineonbit.sustainablefarm.modules.cropstorage.config;

import com.infineonbit.sustainablefarm.core.security.ModuleRoleCatalog;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * The roles this module offers (ADR 0005), granted in the Administration screen: VIEWER reads the
 * module, EDITOR reads and writes it. Without one of them a user does not see the module. Mark a
 * read that another module shows with {@code @SharedRead}; add a finer role here and protect its
 * routes with {@code @RequiresModuleRole(module = "cropstorage")} when the module needs one.
 */
@Configuration
public class CropStorageRoleCatalog {

    public static final String MODULE = "cropstorage";

    @Bean
    ModuleRoleCatalog cropstorageModuleRoleCatalog() {
        return ModuleRoleCatalog.standard(MODULE);
    }
}
