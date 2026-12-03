package com.infineonbit.sustainablefarm.core.security;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * A route open without an account (ADR 0005), for a use that cannot sign in, such as the visitor
 * survey of the tablet at the end of a tour. The identity module lets anonymous requests reach it
 * and the module role check skips it. Keep it rare and narrow: the route must accept only what an
 * anonymous caller may write, and decide that itself (for example, force the channel and ignore
 * any link to an existing record). The CSRF protection still applies.
 */
@Documented
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.METHOD)
public @interface PublicEndpoint {
}
