package com.infineonbit.sustainablefarm.modules.sitesecurity.config;

import com.infineonbit.sustainablefarm.core.security.ModuleRole;
import com.infineonbit.sustainablefarm.core.security.ModuleRoleCatalog;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * The roles this module offers (ADR 0005), granted in the Administration screen. They are the
 * operator roles of {@link SiteSecurityRole}: USER reads the screens its permissions open, in its
 * zones only (both kept by this module); ADMIN reads and changes everything.
 */
@Configuration
public class SiteSecurityRoleCatalog {

    public static final String MODULE = "sitesecurity";

    @Bean
    ModuleRoleCatalog sitesecurityModuleRoleCatalog() {
        return ModuleRoleCatalog.of(MODULE,
                ModuleRole.reader(SiteSecurityRole.USER.name(), "Read the screens and zones the module grants"),
                ModuleRole.writer(SiteSecurityRole.ADMIN.name(), "Read and change everything in the module"));
    }
}
