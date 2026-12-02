package com.infineonbit.sustainablefarm.modules.identity.config;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * The bean exists only while the identity module is enabled ({@code app.identity.enabled}, true by
 * default). With {@code false}, sign-in, sessions and role checks are off and the application runs
 * with open access, as if the module were removed (ADR 0005).
 */
@Documented
@Retention(RetentionPolicy.RUNTIME)
@Target({ElementType.TYPE, ElementType.METHOD})
@ConditionalOnProperty(prefix = "app.identity", name = "enabled", havingValue = "true", matchIfMissing = true)
public @interface IdentityEnabled {
}
