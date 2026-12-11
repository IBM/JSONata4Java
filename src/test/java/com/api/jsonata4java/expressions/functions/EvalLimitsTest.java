package com.api.jsonata4java.expressions.functions;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;
import org.junit.Test;
import com.api.jsonata4java.expressions.EvaluateException;
import com.api.jsonata4java.expressions.Expressions;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

/**
 * An expression evaluated by $eval runs under the caller's timeout and depth
 * limits.
 */
public class EvalLimitsTest {

    private static final ObjectMapper MAPPER = new ObjectMapper();

    private static JsonNode evaluate(String expr, long timeoutMS, int maxDepth) throws Exception {
        return Expressions.parse(expr).evaluate(MAPPER.readTree("{}"), timeoutMS, maxDepth);
    }

    private static void assertLimited(String expr, long timeoutMS, int maxDepth, String messagePart) throws Exception {
        long start = System.currentTimeMillis();
        try {
            evaluate(expr, timeoutMS, maxDepth);
            fail("expected the limits to stop " + expr);
        } catch (EvaluateException e) {
            assertTrue(e.getMessage(), e.getMessage().contains(messagePart));
        }
        long elapsed = System.currentTimeMillis() - start;
        assertTrue("took " + elapsed + "ms", elapsed < timeoutMS + 5000);
    }

    @Test
    public void timeoutAppliesInsideEval() throws Exception {
        // 2^40 calls: only the timeout can stop it
        assertLimited("$eval(\"($f := function($n){ $n <= 0 ? 0 : $f($n - 1) + $f($n - 1) }; $f(40))\")",
            1000, 10000, "timeout");
    }

    @Test
    public void depthLimitAppliesInsideEval() throws Exception {
        assertLimited("$eval(\"($f := function($n){ $f($n + 1) }; $f(0))\")", 10000, 500, "Stack overflow");
    }

    @Test
    public void depthLimitAppliesInsideNestedEval() throws Exception {
        assertLimited("$eval(\"$eval('($f := function($n){ $f($n + 1) }; $f(0))')\")", 10000, 500,
            "Stack overflow");
    }

    @Test
    public void evalStillWorks() throws Exception {
        assertEquals("3", evaluate("$eval(\"1 + 2\")", 1000, 500).toString());
        assertEquals("[2,4,6]", Expressions.parse("$eval(\"[1,2,3].($ * 2)\")").evaluate(MAPPER.readTree("{}")).toString());
    }
}
