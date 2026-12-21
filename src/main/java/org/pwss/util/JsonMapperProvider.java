package org.pwss.util;

import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.json.JsonMapper;

/**
 * Provides the application's shared Jackson {@link ObjectMapper}.
 * <p>
 * Jackson 3 mappers are immutable and thread-safe, so a single instance is shared across the application.
 * The mapper is built with Jackson 2.x default settings to keep JSON serialization and deserialization
 * behaviour unchanged after the Jackson 3 upgrade (for example, Jackson 3 would otherwise fail when a
 * {@code null} value is mapped to a primitive field, and changes some date and property ordering defaults).
 *
 * @author PWSS ORG
 */
public final class JsonMapperProvider {

    /**
     * The shared ObjectMapper instance, configured with Jackson 2.x defaults.
     */
    private static final ObjectMapper MAPPER = JsonMapper.builderWithJackson2Defaults().build();

    private JsonMapperProvider() {
    }

    /**
     * Returns the shared ObjectMapper instance.
     *
     * @return The shared, thread-safe ObjectMapper.
     */
    public static ObjectMapper get() {
        return MAPPER;
    }
}
