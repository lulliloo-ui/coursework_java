package org.example.util;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.NullNode;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class JsonUtilsTest {

    private final ObjectMapper mapper = new ObjectMapper();

    @Test
    void text() throws Exception {
        assertEquals("", JsonUtils.text(null));
        assertEquals("", JsonUtils.text(NullNode.getInstance()));
        assertEquals("abc", JsonUtils.text(mapper.readTree("\"abc\"")));
    }

    @Test
    void numbers() throws Exception {
        assertEquals(1.5, JsonUtils.number(mapper.readTree("1.5")));
        assertNull(JsonUtils.number(mapper.readTree("\"x\"")));
        assertNull(JsonUtils.number(null));
        assertEquals(7, JsonUtils.integer(mapper.readTree("7")));
        assertNull(JsonUtils.integer(null));
    }
}
