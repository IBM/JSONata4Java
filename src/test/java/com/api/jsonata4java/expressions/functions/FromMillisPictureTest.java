package com.api.jsonata4java.expressions.functions;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;
import org.junit.Test;
import com.api.jsonata4java.expressions.EvaluateException;
import com.api.jsonata4java.expressions.Expressions;
import tools.jackson.databind.node.JsonNodeFactory;

/**
 * $fromMillis picture handling (issue #464). Expected values were checked
 * against jsonata.js 1.8.4.
 */
public class FromMillisPictureTest {

    private static String format(long millis, String picture) throws Exception {
        String expr = "$fromMillis(" + millis + ", '" + picture + "')";
        return Expressions.parse(expr).evaluate(JsonNodeFactory.instance.objectNode()).asText();
    }

    @Test
    public void escapedBrackets() throws Exception {
        long t = 1521801216617L; // 2018-03-23
        assertEquals("[Year]: [2018]", format(t, "[[Year]]: [[[Y0001]]]"));
        assertEquals("]", format(t, "]]"));
        assertEquals("a]b]", format(t, "a]]b]]"));
        assertEquals("x[", format(t, "x[["));
        assertEquals("23]]]", format(t, "[D]]]]]]"));
    }

    @Test
    public void unclosedBracketIsAnError() throws Exception {
        try {
            format(1521801216617L, "[");
            fail("expected an error for an unclosed [");
        } catch (EvaluateException e) {
            assertTrue(e.getMessage(), e.getMessage().contains("closing bracket"));
        }
    }

    @Test
    public void weekOfMonthAndWeekNumberingMonth() throws Exception {
        // Tue 29 Jan 2013: week 5 of January
        assertEquals("Week: 5 of January", format(1359460800000L, "Week: [w] of [xNn]"));
        // Sat 1 Jan 2005: still in the last week of December 2004
        assertEquals("2004-W53, week 5 of December", format(1104580800000L, "[X]-W[W], week [w] of [xNn]"));
        // Tue 30 Dec 2014: first week of January 2015
        assertEquals("2015-W01, week 1 of January", format(1419940800000L, "[X]-W[W01], week [w] of [xNn]"));
    }
}
