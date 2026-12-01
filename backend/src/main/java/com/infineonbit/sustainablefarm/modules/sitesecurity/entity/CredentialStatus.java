package com.infineonbit.sustainablefarm.modules.sitesecurity.entity;

import java.util.Arrays;
import java.util.Optional;

/** Stored status of a credential. Expired is not stored: it is read from the end date. */
public enum CredentialStatus {
    ACTIVE("Active"),
    AUTHORIZED("Authorized"),
    REVOKED("Revoked");

    private final String label;

    CredentialStatus(String label) {
        this.label = label;
    }

    /** The value of the API, as the screens show and translate it. */
    public String label() {
        return label;
    }

    /** The value of an API label, ignoring case; empty when it is unknown. */
    public static Optional<CredentialStatus> fromLabel(String label) {
        return label == null ? Optional.empty() : Arrays.stream(values())
                .filter(v -> v.label.equalsIgnoreCase(label.trim()) || v.name().equalsIgnoreCase(label.trim()))
                .findFirst();
    }
}
