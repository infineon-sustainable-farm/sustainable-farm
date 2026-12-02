package com.infineonbit.sustainablefarm.core.security;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * A read route that other modules show, for example a pick list of varieties (ADR 0005): every
 * signed-in user may call it, even without a role in the module. Only on GET methods; a write
 * route keeps needing a role that writes.
 */
@Documented
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.METHOD)
public @interface SharedRead {
}
