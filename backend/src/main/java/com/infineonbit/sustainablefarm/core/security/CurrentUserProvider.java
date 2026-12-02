package com.infineonbit.sustainablefarm.core.security;

import java.util.Optional;

/**
 * Who is calling (ADR 0005). The only security type a module reads.
 *
 * <p>The identity module provides it when it is installed and enabled. Without it the application
 * runs with open access, as before authentication existed: modules must treat "no provider" as
 * "no restriction", which {@link RequiresModuleRole} already does.</p>
 */
public interface CurrentUserProvider {

    /** The signed-in user, or empty for an anonymous request. */
    Optional<CurrentUser> current();
}
