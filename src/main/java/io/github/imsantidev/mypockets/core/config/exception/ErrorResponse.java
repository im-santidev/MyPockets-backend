package io.github.imsantidev.mypockets.core.config.exception;

import java.time.Instant;
import java.util.Map;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
@AllArgsConstructor
public class ErrorResponse {

    private final String message;
    private final int status;
    private final String error;
    private final Instant timestamp;
    private final String path;
    /**
     * A map containing additional details about the error, where the key is a string representing the detail name and the value is a string representing the detail value.
     */
    private final Map<String, String> details;
}
