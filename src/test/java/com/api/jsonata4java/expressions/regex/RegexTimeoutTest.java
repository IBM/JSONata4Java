package com.api.jsonata4java.expressions.regex;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;
import org.junit.Test;
import com.api.jsonata4java.expressions.EvaluateException;
import com.api.jsonata4java.expressions.Expressions;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

/**
 * A regular expression match is stopped by the evaluation timeout.
 */
public class RegexTimeoutTest {

    private static final ObjectMapper MAPPER = new ObjectMapper();

    // backtracks for a long time (many seconds) with java.util.regex
    private static final String INPUT = "\"1,2,3,4,5,6,7,8,9,10,11,12,13,14,15,16,17,18,19,20,21,22,23,24,25,26,27,28,29,30\"";
    private static final String PATTERN = "/^(.*?,){25}P/";

    private static JsonNode evaluate(String expr, long timeoutMS) throws Exception {
        return Expressions.parse(expr).evaluate(MAPPER.readTree("{}"), timeoutMS, 1000);
    }

    private static void assertTimesOut(String expr) throws Exception {
        long start = System.currentTimeMillis();
        try {
            evaluate(expr, 500);
            fail("expected a timeout for " + expr);
        } catch (EvaluateException e) {
            assertTrue(e.getMessage(), e.getMessage().contains("timeout"));
        }
        long elapsed = System.currentTimeMillis() - start;
        assertTrue(expr + " took " + elapsed + "ms", elapsed < 3000);
        assertNoDeadlineLeft();
    }

    private static void assertNoDeadlineLeft() {
        String probe = "probe";
        assertSame("the deadline must not outlive the evaluation", probe, RegexTimeout.guard(probe));
    }

    @Test
    public void containsTimesOut() throws Exception {
        assertTimesOut("$contains(" + INPUT + ", " + PATTERN + ")");
    }

    @Test
    public void matchTimesOut() throws Exception {
        assertTimesOut("$match(" + INPUT + ", " + PATTERN + ")");
    }

    @Test
    public void replaceTimesOut() throws Exception {
        assertTimesOut("$replace(" + INPUT + ", " + PATTERN + ", 'x')");
    }

    @Test
    public void splitTimesOut() throws Exception {
        assertTimesOut("$split(" + INPUT + ", " + PATTERN + ")");
    }

    @Test
    public void regexStillWorksWithAndWithoutLimits() throws Exception {
        assertEquals("\"a+b+c\"", evaluate("$replace('a-b-c', /(\\w)-/, '$1+')", 1000).toString());
        assertEquals("[\"12\",\"345\"]", evaluate("$match('ab12cd345', /[0-9]+/).match", 1000).toString());
        assertEquals("[\"a\",\"b\"]", Expressions.parse("$split('a1b', /[0-9]/)").evaluate(MAPPER.readTree("{}")).toString());
        assertNoDeadlineLeft();
    }

    @Test
    public void deadlineIsClearedAfterAnError() throws Exception {
        try {
            evaluate("$match('abc', /b/) + 1", 1000);
            fail("expected an error");
        } catch (EvaluateException e) {
            // expected
        }
        assertNoDeadlineLeft();
    }
}
