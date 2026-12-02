package com.infineonbit.sustainablefarm.core.security;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Restricts a controller method (or every method of a controller) to the users holding one of
 * these roles in the module; a platform admin always passes. It replaces the default rule of
 * {@link ModuleRoleInterceptor} (a role to read, a role that writes to write): use it when a
 * module needs a finer role than its catalog's defaults (ADR 0005).
 *
 * <p>Checked by {@link ModuleRoleInterceptor}. Without a {@link CurrentUserProvider} (the identity
 * module removed or disabled) the check is skipped: the application runs with open access.</p>
 */
@Documented
@Retention(RetentionPolicy.RUNTIME)
@Target({ElementType.METHOD, ElementType.TYPE})
public @interface RequiresModuleRole {

    /** The module id, as declared by its {@link ModuleRoleCatalog}. */
    String module();

    /** The roles allowed; one is enough. */
    String[] value() default {ModuleRoleCatalog.EDITOR};
}
