package com.api.jsonata4java.expressions;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;
import org.junit.Test;
import com.api.jsonata4java.expressions.utils.Constants;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.node.ArrayNode;
import tools.jackson.databind.node.JsonNodeFactory;
import tools.jackson.databind.node.ObjectNode;

/**
 * $string(value, true) on deeply nested values, the descendant operator and the
 * depth limit, and the default $formatNumber symbols.
 */
public class HardeningTest {

    private static final ObjectMapper MAPPER = new ObjectMapper();

    private static JsonNode nestedArrays(int depth) {
        JsonNode node = JsonNodeFactory.instance.numberNode(1);
        for (int i = 0; i < depth; i++) {
            ArrayNode parent = JsonNodeFactory.instance.arrayNode();
            parent.add(node);
            node = parent;
        }
        return node;
    }

    private static JsonNode nestedObjects(int depth) {
        JsonNode node = JsonNodeFactory.instance.textNode("leaf");
        for (int i = 0; i < depth; i++) {
            ObjectNode parent = JsonNodeFactory.instance.objectNode();
            parent.set("a", node);
            node = parent;
        }
        return node;
    }

    @Test
    public void prettyStringOfDeeplyNestedValue() throws Exception {
        // failed with a Gson exception (not an EvaluateException) past 255 levels
        JsonNode result = Expressions.parse("$string($, true)").evaluate(nestedArrays(300));
        String s = result.asString();
        assertTrue(s.startsWith("[\n  [\n    [\n"));
        assertEquals(MAPPER.readTree(s).toString(), nestedArrays(300).toString());
    }

    @Test
    public void prettyStringMatchesJsonStringify() throws Exception {
        // expected values are JSON.stringify(value, null, 2), as from jsonata.js
        JsonNode data = MAPPER.readTree("{\"a\":1,\"b\":[1,{\"c\":\"x<y>&'=\"}],\"d\":{},\"e\":[],\"f\":null}");
        String expected = "{\n  \"a\": 1,\n  \"b\": [\n    1,\n    {\n      \"c\": \"x<y>&'=\"\n    }\n  ],\n"
            + "  \"d\": {},\n  \"e\": [],\n  \"f\": null\n}";
        assertEquals(expected, Expressions.parse("$string($, true)").evaluate(data).asString());
        assertEquals("[]", Expressions.parse("$string([], true)").evaluate(data).asString());
    }

    @Test
    public void descendantsCountTowardTheDepthLimit() throws Exception {
        Expressions e = Expressions.parse("$count(**)");
        assertEquals("51", e.evaluate(nestedObjects(50), 10000, 100).toString());
        try {
            e.evaluate(nestedObjects(5000), 10000, 100);
            fail("expected the depth limit");
        } catch (EvaluateException ex) {
            assertTrue(ex.getMessage(), ex.getMessage().contains("Stack overflow"));
        }
    }

    @Test
    @SuppressWarnings("deprecation")
    public void changingThePublicSymbolsDoesNotAffectFormatNumber() throws Exception {
        char separator = Constants.DEFAULT_DECIMAL_FORMAT_SYMBOLS.getDecimalSeparator();
        try {
            Constants.DEFAULT_DECIMAL_FORMAT_SYMBOLS.setDecimalSeparator('!');
            assertEquals("\"1234.50\"", Expressions.parse("$formatNumber(1234.5, '0.00')").evaluate(null).toString());
        } finally {
            Constants.DEFAULT_DECIMAL_FORMAT_SYMBOLS.setDecimalSeparator(separator);
        }
        // each caller gets its own copy
        Constants.defaultDecimalFormatSymbols().setDecimalSeparator('!');
        assertEquals('.', Constants.defaultDecimalFormatSymbols().getDecimalSeparator());
    }
}
