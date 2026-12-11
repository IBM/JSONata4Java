package com.api.jsonata4java.test.expressions;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import org.junit.Test;
import com.api.jsonata4java.expressions.EvaluateException;
import com.api.jsonata4java.expressions.Expressions;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

/**
 * Variables assigned by an expression during one evaluation of a shared parsed
 * {@link Expressions} object must not be visible to a later evaluation.
 */
public class SharedExpressionsIsolationTest {

    private static final ObjectMapper MAPPER = new ObjectMapper();

    private static final String SECRET_EXPR = "{\"secret\": $$.secret ? $x := $$.secret : 'absent', \"echo\": $x}";

    @Test
    public void variablesDoNotLeakAcrossEvaluate() throws Exception {
        Expressions shared = Expressions.parse(SECRET_EXPR);
        JsonNode first = shared.evaluate(MAPPER.readTree("{\"secret\":\"A\"}"));
        assertEquals(MAPPER.readTree("{\"secret\":\"A\",\"echo\":\"A\"}"), first);

        JsonNode second = shared.evaluate(MAPPER.readTree("{}"));
        assertEquals(MAPPER.readTree("{\"secret\":\"absent\"}"), second);
        assertFalse(second.toString().contains("\"A\""));
    }

    @Test
    public void variablesDoNotLeakAcrossEvaluateSynced() throws Exception {
        Expressions shared = Expressions.parse(SECRET_EXPR);
        shared.evaluateSynced(MAPPER.readTree("{\"secret\":\"A\"}"));
        assertEquals(MAPPER.readTree("{\"secret\":\"absent\"}"), shared.evaluateSynced(MAPPER.readTree("{}")));
        assertEquals(MAPPER.readTree("{\"secret\":\"absent\"}"),
            shared.evaluateSynced(MAPPER.readTree("{}"), 10000L, 1000));
    }

    @Test
    public void declaredFunctionsDoNotLeakAcrossEvaluate() throws Exception {
        Expressions shared = Expressions.parse("[$$.def ? $f := function($v){ 'leaked' } : 'none', $f(1)]");
        shared.evaluate(MAPPER.readTree("{\"def\":true}"));
        try {
            JsonNode second = shared.evaluate(MAPPER.readTree("{}"));
            assertFalse(second != null && second.toString().contains("leaked"));
        } catch (EvaluateException e) {
            // expected: $f was defined only in the first evaluation's frame
            assertTrue(e.getMessage().contains("$f"));
        }
    }

    @Test
    public void hostBindingsStillVisible() throws Exception {
        Expressions shared = Expressions.parse("{\"b\": $bound, \"x\": $$.v ? $x := $$.v : 'none', \"echo\": $x}");
        shared.getEnvironment().setVariable("$bound", MAPPER.readTree("\"host\""));
        assertEquals(MAPPER.readTree("{\"b\":\"host\",\"x\":1,\"echo\":1}"),
            shared.evaluate(MAPPER.readTree("{\"v\":1}")));
        assertEquals(MAPPER.readTree("{\"b\":\"host\",\"x\":\"none\"}"),
            shared.evaluate(MAPPER.readTree("{}")));
    }
}
