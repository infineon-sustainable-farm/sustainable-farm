package com.infineonbit.sustainablefarm.modules.sitesecurity.entity;

import java.util.Arrays;
import java.util.Optional;

/** Outcome of a passage at a gate. */
public enum AccessOutcome {
    APPROVED("Approved"),
    DENIED("Denied");

    private final String label;

    AccessOutcome(String label) {
        this.label = label;
    }

    /** The value of the API, as the screens show and translate it. */
    public String label() {
        return label;
    }

    /** The value of an API label, ignoring case; empty when it is unknown. */
    public static Optional<AccessOutcome> fromLabel(String label) {
        return label == null ? Optional.empty() : Arrays.stream(values())
                .filter(v -> v.label.equalsIgnoreCase(label.trim()) || v.name().equalsIgnoreCase(label.trim()))
                .findFirst();
    }
}
