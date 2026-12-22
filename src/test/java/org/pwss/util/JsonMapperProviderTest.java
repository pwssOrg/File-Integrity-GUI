package org.pwss.util;

import org.junit.jupiter.api.Test;
import org.pwss.model.entity.File;
import org.pwss.model.request.user.LoginUserRequest;
import org.pwss.model.response.LoginResponse;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;

import java.util.Date;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class JsonMapperProviderTest {

    private final ObjectMapper mapper = JsonMapperProvider.get();

    @Test
    void testSharedInstance() {
        assertSame(JsonMapperProvider.get(), JsonMapperProvider.get(), "The mapper should be a shared instance");
    }

    @Test
    void testSerializeRequestRecord() {
        String json = mapper.writeValueAsString(new LoginUserRequest("user", "pass", "key"));

        assertEquals("{\"username\":\"user\",\"password\":\"pass\",\"licenseKey\":\"key\"}", json,
                "Request records should serialize with declaration-ordered properties");
    }

    @Test
    void testDeserializeResponseRecord() {
        assertTrue(mapper.readValue("{\"successful\":true}", LoginResponse.class).successful());
    }

    @Test
    void testDeserializeDateFromTimestampAndIsoString() {
        File fromTimestamp = mapper.readValue(
                "{\"id\":1,\"path\":\"/a/b.txt\",\"basename\":\"b.txt\",\"directory\":\"/a\",\"size\":42,\"mtime\":1700000000000}",
                File.class);
        File fromIso = mapper.readValue(
                "{\"id\":1,\"path\":\"/a/b.txt\",\"basename\":\"b.txt\",\"directory\":\"/a\",\"size\":42,\"mtime\":\"2023-11-14T22:13:20.000+00:00\"}",
                File.class);

        assertEquals(new Date(1700000000000L), fromTimestamp.mtime());
        assertEquals(new Date(1700000000000L), fromIso.mtime());
        assertEquals(42L, fromIso.size());
    }

    @Test
    void testJackson2DefaultsArePreserved() {
        // Jackson 3 defaults would fail on null primitives; Jackson 2 behaviour maps them to their default value.
        File file = mapper.readValue("{\"id\":null,\"size\":null,\"mtime\":null}", File.class);

        assertEquals(0L, file.id());
        assertEquals(0L, file.size());
        assertNull(file.mtime());
    }

    @Test
    void testUnknownPropertiesStillFail() {
        assertThrows(JacksonException.class,
                () -> mapper.readValue("{\"successful\":true,\"unexpected\":1}", LoginResponse.class),
                "Unknown properties should fail as they did with the Jackson 2 defaults");
    }
}
