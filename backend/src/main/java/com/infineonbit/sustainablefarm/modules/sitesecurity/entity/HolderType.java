package com.infineonbit.sustainablefarm.modules.sitesecurity.entity;

import java.util.Arrays;
import java.util.Optional;

/** Who holds a credential or passes a gate. UNKNOWN only in the access log, for an unidentified person. */
public enum HolderType {
    STAFF("Staff"),
    SERVICE("Service"),
    SECURITY("Security"),
    VISITOR("Visitor"),
    UNKNOWN("Unknown");

    private final String label;

    HolderType(String label) {
        this.label = label;
    }

    /** The value of the API, as the screens show and translate it. */
    public String label() {
        return label;
    }

    /** The value of an API label, ignoring case; empty when it is unknown. */
    public static Optional<HolderType> fromLabel(String label) {
        return label == null ? Optional.empty() : Arrays.stream(values())
                .filter(v -> v.label.equalsIgnoreCase(label.trim()) || v.name().equalsIgnoreCase(label.trim()))
                .findFirst();
    }
}
