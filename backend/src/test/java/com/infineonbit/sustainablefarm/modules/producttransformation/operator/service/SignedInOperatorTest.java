package com.infineonbit.sustainablefarm.modules.producttransformation.operator.service;

import com.infineonbit.sustainablefarm.core.security.CurrentUser;
import com.infineonbit.sustainablefarm.core.security.CurrentUserProvider;
import com.infineonbit.sustainablefarm.modules.producttransformation.operator.model.Operator;
import com.infineonbit.sustainablefarm.modules.producttransformation.operator.repository.OperatorRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * A stage record names the person who recorded it (issue #118): the operator is the signed-in
 * person, never a code picked in the request. Without the identity module the application keeps
 * the requested code, as before authentication.
 */
class SignedInOperatorTest {

    private static final String MODULE = "producttransformation";

    @SuppressWarnings("unchecked")
    private static SignedInOperator detached(OperatorRepository operators) {
        ObjectProvider<CurrentUserProvider> provider = mock(ObjectProvider.class);
        when(provider.getIfAvailable()).thenReturn(null);
        return new SignedInOperator(provider, operators);
    }

    @SuppressWarnings("unchecked")
    private static SignedInOperator signedIn(OperatorRepository operators, CurrentUser user) {
        ObjectProvider<CurrentUserProvider> provider = mock(ObjectProvider.class);
        when(provider.getIfAvailable()).thenReturn(() -> Optional.ofNullable(user));
        return new SignedInOperator(provider, operators);
    }

    private static Operator operator(String code, Long personId) {
        Operator operator = new Operator();
        operator.setOperatorId(code);
        operator.setPersonId(personId);
        return operator;
    }

    private static CurrentUser user(Long personId, String role) {
        return new CurrentUser(1L, personId, "Awa Traore", false, Map.of(MODULE, role));
    }

    @Test
    void theSignedInPersonIsTheOperatorOfTheRecord_whateverTheRequestSays() {
        OperatorRepository operators = mock(OperatorRepository.class);
        Operator own = operator("OP-OWN", 7L);
        when(operators.findByPersonId(7L)).thenReturn(Optional.of(own));
        SignedInOperator signedInOperator = signedIn(operators, user(7L, "OPERATOR"));

        assertThat(signedInOperator.current()).contains(own);
        assertThat(signedInOperator.forNewRecord("OP-SOMEONE-ELSE")).isSameAs(own);
        verify(operators, never()).findByOperatorId(anyString());
    }

    @Test
    void aSignedInPersonWithoutAnOperatorRecord_isRefused() {
        OperatorRepository operators = mock(OperatorRepository.class);
        when(operators.findByPersonId(7L)).thenReturn(Optional.empty());
        SignedInOperator signedInOperator = signedIn(operators, user(7L, "OPERATOR"));

        assertThatThrownBy(signedInOperator::current)
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(error -> assertThat(((ResponseStatusException) error).getStatusCode())
                        .isEqualTo(HttpStatus.FORBIDDEN));
    }

    @Test
    void anAnonymousRequest_isRefused() {
        OperatorRepository operators = mock(OperatorRepository.class);
        SignedInOperator signedInOperator = signedIn(operators, null);

        assertThatThrownBy(signedInOperator::current)
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(error -> assertThat(((ResponseStatusException) error).getStatusCode())
                        .isEqualTo(HttpStatus.UNAUTHORIZED));
    }

    @Test
    void withoutIdentity_theRequestedOperatorCodeIsKept() {
        OperatorRepository operators = mock(OperatorRepository.class);
        Operator requested = operator("OP-REQUESTED", 9L);
        when(operators.findByOperatorId("OP-REQUESTED")).thenReturn(Optional.of(requested));
        SignedInOperator open = detached(operators);

        assertThat(open.current()).isEmpty();
        assertThat(open.forNewRecord("OP-REQUESTED")).isSameAs(requested);
        assertThat(open.forNewRecord(null)).isNull();
    }

    @Test
    void withoutIdentity_anUnknownOperatorCodeIsRefused() {
        OperatorRepository operators = mock(OperatorRepository.class);
        when(operators.findByOperatorId("OP-UNKNOWN")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> detached(operators).forNewRecord("OP-UNKNOWN"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("OP-UNKNOWN");
    }
}
