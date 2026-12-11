package com.api.jsonata4java.expressions;

import static org.junit.Assert.assertEquals;
import org.junit.Test;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

/**
 * = and != follow jsonata.js: false when either side is undefined, otherwise a
 * deep comparison by value (issue #464).
 */
public class EqualityOperatorTest {

    private static final ObjectMapper MAPPER = new ObjectMapper();

    private static JsonNode eval(String expr, String json) throws Exception {
        return Expressions.parse(expr).evaluate(MAPPER.readTree(json));
    }

    private static void assertResult(String expr, String json, String expected) throws Exception {
        assertEquals(expr, MAPPER.readTree(expected), eval(expr, json));
    }

    @Test
    public void undefinedOperandIsNeverEqualOrUnequal() throws Exception {
        assertResult("null = nothing", "{}", "false");
        assertResult("null != nothing", "{}", "false");
        assertResult("1 = nothing", "{}", "false");
        assertResult("1 != nothing", "{}", "false");
        assertResult("nothing = nothing", "{}", "false");
        assertResult("nothing != nothing", "{}", "false");
    }

    @Test
    public void jsonNullIsAValue() throws Exception {
        assertResult("null = null", "{}", "true");
        assertResult("null != null", "{}", "false");
        assertResult("a = null", "{\"a\":null}", "true");
        assertResult("a != 1", "{\"a\":null}", "true");
    }

    @Test
    public void inputDataComparesByValueWithLiterals() throws Exception {
        assertResult("data = [1, 2, 3, 4]", "{\"data\":[1,2,3,4]}", "true");
        assertResult("data != [1, 2, 3, 4]", "{\"data\":[1,2,3,4]}", "false");
        assertResult("data = [1, 2, 3]", "{\"data\":[1,2,3,4]}", "false");
        assertResult("obj = {'a': 1, 'b': [2, 3]}", "{\"obj\":{\"b\":[2,3],\"a\":1}}", "true");
        assertResult("obj = {'a': 1, 'b': [2, 4]}", "{\"obj\":{\"b\":[2,3],\"a\":1}}", "false");
        assertResult("obj = {'a': 1}", "{\"obj\":{\"a\":1,\"b\":2}}", "false");
        assertResult("n = 1.0", "{\"n\":1}", "true");
    }

    @Test
    public void differentTypesAreUnequal() throws Exception {
        assertResult("[1] = 1", "{}", "false");
        assertResult("[1] != 1", "{}", "true");
        assertResult("'1' = 1", "{}", "false");
        assertResult("true = 1", "{}", "false");
    }

    @Test
    public void notEqualFilterSkipsMissingFields() throws Exception {
        assertResult("items[status != 'paid'].id",
            "{\"items\":[{\"id\":1,\"status\":\"paid\"},{\"id\":2,\"status\":\"open\"},{\"id\":3}]}", "2");
    }
}
