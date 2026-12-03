package com.infineonbit.sustainablefarm.modules.producttransformation.operator.service;

import com.infineonbit.sustainablefarm.core.security.CurrentUser;
import com.infineonbit.sustainablefarm.core.security.CurrentUserProvider;
import com.infineonbit.sustainablefarm.modules.producttransformation.operator.model.Operator;
import com.infineonbit.sustainablefarm.modules.producttransformation.operator.repository.OperatorRepository;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

import java.util.Optional;

/**
 * The operator record of the signed-in person (ADR 0005). A stage record names the person who
 * recorded it, never a person picked in a list: the controller asks this component instead of
 * trusting the request.
 *
 * <p>The identity module is detachable. Without a {@link CurrentUserProvider} the application
 * runs with open access (development, tests), and the requested operator code is kept; with the
 * identity module, a signed-in person without an operator record is refused.</p>
 */
@Component
public class SignedInOperator {

    private final ObjectProvider<CurrentUserProvider> currentUserProvider;
    private final OperatorRepository operators;

    public SignedInOperator(ObjectProvider<CurrentUserProvider> currentUserProvider,
            OperatorRepository operators) {
        this.currentUserProvider = currentUserProvider;
        this.operators = operators;
    }

    /**
     * The operator record of the signed-in person.
     *
     * @return empty when the identity module is detached (open access)
     * @throws ResponseStatusException 401 without a signed-in user, 403 when the person holds no
     *                                 operator record in product transformation
     */
    public Optional<Operator> current() {
        CurrentUserProvider provider = currentUserProvider.getIfAvailable();
        if (provider == null) {
            return Optional.empty();
        }
        CurrentUser user = provider.current().orElseThrow(
                () -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Sign in to continue."));
        return Optional.of(operators.findByPersonId(user.personId()).orElseThrow(
                () -> new ResponseStatusException(HttpStatus.FORBIDDEN,
                        "Your account is not registered as an operator of product transformation.")));
    }

    /**
     * The operator to store on a new stage record: the signed-in person when identity is on, the
     * requested business code otherwise (open access, and records created before this rule).
     *
     * @param requestedOperatorId the operator code of the request, used only without identity
     */
    public Operator forNewRecord(String requestedOperatorId) {
        return current().orElseGet(() -> requestedOperatorId == null ? null
                : operators.findByOperatorId(requestedOperatorId).orElseThrow(
                        () -> new IllegalArgumentException(
                                "Operator not found with ID: " + requestedOperatorId)));
    }
}
