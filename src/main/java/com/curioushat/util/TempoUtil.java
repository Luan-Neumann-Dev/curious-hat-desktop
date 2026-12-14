package com.curioushat.util;

import java.time.Duration;
import java.time.OffsetDateTime;
import java.time.format.DateTimeParseException;

/** Formata o tempo restante até um hat expirar. */
public final class TempoUtil {

    private TempoUtil() {
    }

    public static String restante(String expiraEmIso) {
        if (expiraEmIso == null || expiraEmIso.isBlank()) return null;
        try {
            Duration d = Duration.between(OffsetDateTime.now(), OffsetDateTime.parse(expiraEmIso));
            if (d.isNegative()) return "expirado";
            long h = d.toHours();
            long m = d.toMinutesPart();
            return h > 0 ? h + "h " + m + "m" : m + "m";
        } catch (DateTimeParseException e) {
            return expiraEmIso; // formato desconhecido: mostra como veio
        }
    }
}
