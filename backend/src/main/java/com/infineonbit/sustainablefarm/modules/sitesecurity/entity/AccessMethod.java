package com.infineonbit.sustainablefarm.modules.sitesecurity.entity;

import java.util.Arrays;
import java.util.Optional;

/** How a passage was checked at a gate. */
public enum AccessMethod {
    BIOMETRIC_SCAN("Biometric Scan"),
    KEYCARD_REJECT("Keycard Reject"),
    RFID_PASS("RFID Pass"),
    QR_GUEST_CODE("QR Guest Code"),
    PIN_KEYCARD("PIN + Keycard"),
    MANUAL_GATE_OPEN("Manual Gate Open");

    private final String label;

    AccessMethod(String label) {
        this.label = label;
    }

    /** The value of the API, as the screens show and translate it. */
    public String label() {
        return label;
    }

    /** The value of an API label, ignoring case; empty when it is unknown. */
    public static Optional<AccessMethod> fromLabel(String label) {
        return label == null ? Optional.empty() : Arrays.stream(values())
                .filter(v -> v.label.equalsIgnoreCase(label.trim()) || v.name().equalsIgnoreCase(label.trim()))
                .findFirst();
    }
}
