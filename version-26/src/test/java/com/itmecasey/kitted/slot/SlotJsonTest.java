package com.itmecasey.kitted.slot;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.google.gson.JsonParser;
import com.itmecasey.kitted.api.MergePolicy;
import com.itmecasey.kitted.api.SlotDefinition;
import org.junit.jupiter.api.Test;

class SlotJsonTest {
    private static SlotDefinition parse(String json) {
        return SlotJson.parse(JsonParser.parseString(json), "kitted:ring", "pack");
    }

    @Test
    void emptyObjectUsesTheFileNameAndDefaults() {
        assertEquals(new SlotDefinition("kitted:ring", 1, null, 0, MergePolicy.HIGHEST, 0, "pack"), parse("{}"));
    }

    @Test
    void readsEveryField() {
        assertEquals(new SlotDefinition("mymod:band", 2, "mymod:slot/band", 9, MergePolicy.ADD, 4, "pack"),
                parse("{\"id\":\"mymod:band\",\"size\":2,\"icon\":\"mymod:slot/band\",\"priority\":9,"
                        + "\"merge_policy\":\"add\",\"max_size\":4}"));
    }

    @Test
    void rejectsMistakes() {
        for (String bad : new String[] {"[]", "{\"sise\":2}", "{\"size\":1.5}", "{\"size\":\"2\"}", "{\"max_size\":0}",
                "{\"merge_policy\":\"sum\"}", "{\"id\":\"ring\"}"}) {
            assertThrows(IllegalArgumentException.class, () -> parse(bad), bad);
        }
    }
}
