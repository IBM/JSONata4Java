package com.api.jsonata4java.expressions.utils;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;
import org.junit.After;
import org.junit.Test;
import com.api.jsonata4java.expressions.EvaluateException;
import com.api.jsonata4java.expressions.Expressions;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

/**
 * The maximum string length bounds the strings created by &amp;, $join, $pad and
 * $replace, and $pad builds its padding in linear time.
 */
public class EvaluationLimitsTest {

    private static final ObjectMapper MAPPER = new ObjectMapper();

    @After
    public void restoreDefault() {
        EvaluationLimits.setMaxStringLength(EvaluationLimits.DEFAULT_MAX_STRING_LENGTH);
    }

    private static JsonNode eval(String expr) throws Exception {
        return Expressions.parse(expr).evaluate(MAPPER.readTree("{}"), 10000, 1000);
    }

    private static void assertTooLong(String expr) throws Exception {
        long start = System.currentTimeMillis();
        try {
            eval(expr);
            fail("expected the maximum string length to stop " + expr);
        } catch (EvaluateException e) {
            assertTrue(e.getMessage(), e.getMessage().contains("maximum string length"));
        }
        long elapsed = System.currentTimeMillis() - start;
        assertTrue(expr + " took " + elapsed + "ms", elapsed < 5000);
    }

    @Test
    public void padIsLinear() throws Exception {
        long start = System.currentTimeMillis();
        // took minutes when padding was built by repeated string concatenation
        assertEquals("2000000", eval("$length($pad('x', 2000000))").toString());
        assertEquals("2000000", eval("$length($pad('x', -2000000, '😀ab'))").toString());
        assertTrue(System.currentTimeMillis() - start < 5000);
    }

    @Test
    public void padResultsAreUnchanged() throws Exception {
        assertEquals("\"abc--\"", eval("$pad('abc', 5, '-')").toString());
        assertEquals("\"xyxabc\"", eval("$pad('abc', -6, 'xy')").toString());
        assertEquals("\"abc  \"", eval("$pad('abc', 5)").toString());
        assertEquals("\"abc\"", eval("$pad('abc', 2)").toString());
    }

    @Test
    public void hugePadWidthIsAnError() throws Exception {
        assertTooLong("$pad('x', 1000000000)");
        assertTooLong("$pad('x', -1e12)");
    }

    @Test
    public void loweredLimitStopsStringGrowth() throws Exception {
        EvaluationLimits.setMaxStringLength(1_000_000);
        // doubling a string: ran out of memory before
        assertTooLong("($f := function($s, $n){ $n = 0 ? $s : $f($s & $s, $n - 1) }; $f('a', 40))");
        assertTooLong("$join($map([1..1000], function($v){ $pad('', 2000) }))");
        assertTooLong("$pad('x', 2000000)");
        // each "$0" repeats the whole 1000-char match
        assertTooLong("$replace($pad('', 1000, 'a'), /a+/, $join($map([1..2000], function($v){ '$0' })))");
        // within the limit everything still works
        assertEquals("1000000", eval("$length($pad('x', 1000000))").toString());
        assertEquals("\"ab-ab\"", eval("$replace('ab', /ab/, '$0-$0')").toString());
    }

    @Test
    public void limitMustBePositive() {
        try {
            EvaluationLimits.setMaxStringLength(0);
            fail("expected IllegalArgumentException");
        } catch (IllegalArgumentException e) {
            // expected
        }
        assertEquals(EvaluationLimits.DEFAULT_MAX_STRING_LENGTH, EvaluationLimits.getMaxStringLength());
    }
}
