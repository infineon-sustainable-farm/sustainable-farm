package com.infineonbit.sustainablefarm.modules.sitesecurity.entity;

import java.util.Arrays;
import java.util.Optional;

/** Direction of a passage at a gate. */
public enum AccessAction {
    ENTRY("Entry"),
    EXIT("Exit");

    private final String label;

    AccessAction(String label) {
        this.label = label;
    }

    /** The value of the API, as the screens show and translate it. */
    public String label() {
        return label;
    }

    /** The value of an API label, ignoring case; empty when it is unknown. */
    public static Optional<AccessAction> fromLabel(String label) {
        return label == null ? Optional.empty() : Arrays.stream(values())
                .filter(v -> v.label.equalsIgnoreCase(label.trim()) || v.name().equalsIgnoreCase(label.trim()))
                .findFirst();
    }
}
