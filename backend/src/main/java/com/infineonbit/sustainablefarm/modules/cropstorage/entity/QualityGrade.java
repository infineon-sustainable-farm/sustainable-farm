package com.infineonbit.sustainablefarm.modules.cropstorage.entity;

import com.infineonbit.sustainablefarm.core.exception.BadRequestException;

import java.util.Locale;

/** Quality grade of a batch or of a quality check, A best. */
public enum QualityGrade {
    A,
    B,
    C;

    /** The grade of a code such as {@code "a"} or {@code " B "}; {@code null} or blank gives {@code null}. */
    public static QualityGrade fromCode(String code) {
        if (code == null || code.isBlank()) {
            return null;
        }
        try {
            return valueOf(code.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            throw new BadRequestException("Unknown quality grade " + code + ": expected A, B or C");
        }
    }
}
