package io.github.imsantidev.mypockets.core.config;

/**
 * Header where the client sends the time zone of the user, needed to know which day it is for them.
 * Its value is an IANA name such as {@code Europe/Madrid}; an unknown one is a 400.
 */
public final class UserTimeZone {

    public static final String HEADER = "Time-Zone";

    /**
     * Time zone used when the client does not send the header.
     */
    public static final String DEFAULT = "America/Bogota";

    private UserTimeZone() {
    }
}
