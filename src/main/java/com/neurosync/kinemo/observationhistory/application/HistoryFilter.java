package com.neurosync.kinemo.observationhistory.application;
import java.time.Instant;
import java.util.Locale;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
public record HistoryFilter(Instant from, Instant to, String type, String severity, Boolean reviewed) {
    public HistoryFilter {
        type = type == null || type.isBlank() ? "all" : type.toLowerCase(Locale.ROOT);
        severity = severity == null || severity.isBlank() ? null : severity.toUpperCase(Locale.ROOT);
        if ((from != null && to != null && from.isAfter(to))
            || !java.util.Set.of("all","crisis","observation").contains(type)
            || (severity != null && !java.util.Set.of("MILD","MODERATE","SEVERE").contains(severity))
            || (type.equals("observation") && severity != null))
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Filtros inválidos: revisa las fechas, el tipo y la intensidad.");
    }
}
