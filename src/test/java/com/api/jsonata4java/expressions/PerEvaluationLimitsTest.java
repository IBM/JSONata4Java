package com.api.jsonata4java.expressions;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;
import org.junit.Test;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

/**
 * Limits on a shared Expressions object apply to each evaluation with a fresh
 * time and depth budget.
 */
public class PerEvaluationLimitsTest {

    private static final ObjectMapper MAPPER = new ObjectMapper();

    private static final String RECURSE = "($f := function($n){ $n <= 0 ? 0 : $f($n - 1) }; $f(depth))";

    private static final String EXPONENTIAL = "($f := function($n){ $n <= 0 ? 0 : $f($n - 1) + $f($n - 1) }; $f(40))";

    private static JsonNode data(String json) throws Exception {
        return MAPPER.readTree(json);
    }

    @Test
    public void timeoutClockRestartsForEachEvaluation() throws Exception {
        Expressions e = Expressions.parse("x + 1");
        assertEquals("2", e.evaluate(data("{\"x\":1}"), 100, 50).toString());
        Thread.sleep(250);
        // used to fail with a timeout: the clock still ran from the first call
        assertEquals("3", e.evaluate(data("{\"x\":2}")).toString());
        assertEquals("4", e.evaluateSynced(data("{\"x\":3}")).toString());
    }

    @Test
    public void timeboxedLimitsStillApplyToLaterEvaluations() throws Exception {
        Expressions e = Expressions.parse(EXPONENTIAL);
        e.timeboxExpression(300, 10000);
        Thread.sleep(400);
        long start = System.currentTimeMillis();
        try {
            e.evaluate(data("{}"));
            fail("expected a timeout");
        } catch (EvaluateException ex) {
            assertTrue(ex.getMessage(), ex.getMessage().contains("timeout"));
        }
        long elapsed = System.currentTimeMillis() - start;
        // the full 300 ms budget, counted from the start of this evaluation
        assertTrue("took " + elapsed + "ms", elapsed >= 250 && elapsed < 5000);
    }

    @Test
    public void depthCountRestartsAfterAFailedEvaluation() throws Exception {
        Expressions e = Expressions.parse(RECURSE);
        e.timeboxExpression(10000, 200);
        try {
            e.evaluate(data("{\"depth\":1000}"));
            fail("expected the depth limit");
        } catch (EvaluateException ex) {
            assertTrue(ex.getMessage(), ex.getMessage().contains("Stack overflow"));
        }
        // used to fail too: the depth count was left where the failure happened
        assertEquals("0", e.evaluate(data("{\"depth\":5}")).toString());
    }
}
