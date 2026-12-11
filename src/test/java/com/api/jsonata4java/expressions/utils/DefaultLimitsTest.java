package com.api.jsonata4java.expressions.utils;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;
import org.junit.After;
import org.junit.Test;
import com.api.jsonata4java.Expression;
import com.api.jsonata4java.expressions.EvaluateException;
import com.api.jsonata4java.expressions.EvaluateRuntimeException;
import com.api.jsonata4java.expressions.Expressions;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

/**
 * Opt-in JVM-wide default timeout and maximum depth, and the maximum array
 * length.
 */
public class DefaultLimitsTest {

    private static final ObjectMapper MAPPER = new ObjectMapper();

    private static final String SLOW = "($f := function($n){ $n <= 0 ? 0 : $f($n - 1) + $f($n - 1) }; $f(40))";

    private static final String DEEP = "($f := function($n){ $n <= 0 ? 0 : $f($n - 1) }; $f(depth))";

    @After
    public void restoreDefaults() {
        EvaluationLimits.setDefaultTimeout(0);
        EvaluationLimits.setDefaultMaxDepth(0);
        EvaluationLimits.setMaxArrayLength(Integer.MAX_VALUE);
    }

    private static JsonNode json(String s) throws Exception {
        return MAPPER.readTree(s);
    }

    private static void assertFails(String expected, ThrowingRunnable r) throws Exception {
        long start = System.currentTimeMillis();
        try {
            r.run();
            fail("expected an error containing \"" + expected + "\"");
        } catch (EvaluateException | EvaluateRuntimeException e) {
            assertTrue(e.getMessage(), e.getMessage().contains(expected));
        }
        long elapsed = System.currentTimeMillis() - start;
        assertTrue("took " + elapsed + "ms", elapsed < 5000);
    }

    interface ThrowingRunnable {
        void run() throws Exception;
    }

    @Test
    public void noLimitsUnlessSet() throws Exception {
        assertEquals(0L, EvaluationLimits.getDefaultTimeout());
        assertEquals(0, EvaluationLimits.getDefaultMaxDepth());
        assertEquals(Integer.MAX_VALUE, EvaluationLimits.getMaxArrayLength());
        assertEquals("0", Expressions.parse(DEEP).evaluate(json("{\"depth\":300}")).toString());
    }

    @Test
    public void defaultTimeoutAppliesToPlainEvaluate() throws Exception {
        EvaluationLimits.setDefaultTimeout(200);
        assertFails("timeout", () -> Expressions.parse(SLOW).evaluate(json("{}")));
        assertFails("timeout", () -> Expression.jsonata(SLOW).evaluate(json("{}")));
        // also stops regular expressions that run long within one step
        assertFails("timeout", () -> Expressions.parse("$match(s, /^(.*?,){25}P/)")
            .evaluate(json("{\"s\":\"1,2,3,4,5,6,7,8,9,10,11,12,13,14,15,16,17,18,19,20,21,22,23,24,25,26,27,28,29,30\"}")));
    }

    @Test
    public void defaultMaxDepthAppliesToPlainEvaluate() throws Exception {
        EvaluationLimits.setDefaultMaxDepth(100);
        assertFails("Stack overflow", () -> Expressions.parse(DEEP).evaluate(json("{\"depth\":300}")));
        assertEquals("0", Expressions.parse(DEEP).evaluate(json("{\"depth\":5}")).toString());
    }

    @Test
    public void defaultsSetLaterApplyToExistingExpressions() throws Exception {
        Expressions e = Expressions.parse(DEEP);
        assertEquals("0", e.evaluate(json("{\"depth\":300}")).toString());
        EvaluationLimits.setDefaultMaxDepth(100);
        assertFails("Stack overflow", () -> e.evaluate(json("{\"depth\":300}")));
        EvaluationLimits.setDefaultMaxDepth(0);
        assertEquals("0", e.evaluate(json("{\"depth\":300}")).toString());
    }

    @Test
    public void ownLimitsTakePrecedence() throws Exception {
        EvaluationLimits.setDefaultMaxDepth(100);
        assertEquals("0", Expressions.parse(DEEP).evaluate(json("{\"depth\":300}"), 10000, 100000).toString());
        Expressions e = Expressions.parse(DEEP);
        e.timeboxExpression(10000, 100000);
        assertEquals("0", e.evaluate(json("{\"depth\":300}")).toString());
    }

    @Test
    public void maxArrayLengthStopsArrayGrowth() throws Exception {
        EvaluationLimits.setMaxArrayLength(100000);
        // cartesian growth through paths
        assertFails("maximum array length", () -> Expressions.parse("[1..1000].[1..1000]").evaluate(json("{}")));
        // doubling with $append
        assertFails("maximum array length",
            () -> Expressions.parse("($f := function($a, $n){ $n = 0 ? $a : $f($append($a, $a), $n - 1) }; $f([1], 40))")
                .evaluate(json("{}")));
        assertFails("maximum array length", () -> Expressions.parse("[1..200000]").evaluate(json("{}")));
        assertFails("maximum array length", () -> Expressions.parse("[1..60000, 1..60000]").evaluate(json("{}")));
        // within the limit
        assertEquals("100000", Expressions.parse("$count([1..1000].[1..100])").evaluate(json("{}")).toString());
    }

    @Test
    public void invalidValuesAreRejected() {
        for (Runnable r : new Runnable[] {
            () -> EvaluationLimits.setDefaultTimeout(-1),
            () -> EvaluationLimits.setDefaultMaxDepth(-1),
            () -> EvaluationLimits.setMaxArrayLength(0)
        }) {
            try {
                r.run();
                fail("expected IllegalArgumentException");
            } catch (IllegalArgumentException e) {
                // expected
            }
        }
    }
}
