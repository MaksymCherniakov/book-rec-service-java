package com.example.bookrecservice.importer.report;

import tools.jackson.databind.SerializationFeature;
import tools.jackson.databind.json.JsonMapper;

import java.time.Duration;

/**
 * JSON and time text for the import reports in the log.
 */
public final class Json {

    private static final JsonMapper MAPPER = JsonMapper.builder().enable(SerializationFeature.INDENT_OUTPUT).build();

    private Json() {
    }

    /**
     * @return the value as JSON, every item on its own line
     */
    public static String pretty(Object value) {
        return MAPPER.writeValueAsString(value);
    }

    /**
     * @return the duration as {@code hours:minutes:seconds}, for example {@code 0:03:17}
     */
    public static String duration(Duration duration) {
        return "%d:%02d:%02d".formatted(duration.toHours(), duration.toMinutesPart(), duration.toSecondsPart());
    }

}
