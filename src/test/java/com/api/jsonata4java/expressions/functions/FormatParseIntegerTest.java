package com.api.jsonata4java.expressions.functions;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;
import org.junit.Test;
import com.api.jsonata4java.expressions.EvaluateException;
import com.api.jsonata4java.expressions.Expressions;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

/**
 * $formatInteger and $parseInteger (issue #470). Unless noted, expected values
 * match jsonata.js 1.8.4; the full jsonata.js test groups run in
 * AgnosticTestSuite.
 */
public class FormatParseIntegerTest {

    private static final ObjectMapper MAPPER = new ObjectMapper();

    private static JsonNode eval(String expr) throws Exception {
        return Expressions.parse(expr).evaluate(MAPPER.readTree("{\"n\":[1,22,333],\"s\":[\"one\",\"twenty-two\"]}"));
    }

    private static void assertEval(String expr, String expectedJson) throws Exception {
        // compare serialized JSON: Jackson's equals() also compares node classes (IntNode vs LongNode)
        assertEquals(expr, MAPPER.readTree(expectedJson).toString(), String.valueOf(eval(expr)));
    }

    private static void assertError(String expr, String messagePart) throws Exception {
        try {
            eval(expr);
            fail("expected an error for " + expr);
        } catch (EvaluateException e) {
            assertTrue(expr + ": " + e.getMessage(), e.getMessage().contains(messagePart));
        }
    }

    @Test
    public void formats() throws Exception {
        assertEval("$formatInteger(2789, 'w')", "\"two thousand, seven hundred and eighty-nine\"");
        assertEval("$formatInteger(1999, 'I')", "\"MCMXCIX\"");
        assertEval("$formatInteger(-3, '0000')", "\"-0003\"");
        assertEval("$formatInteger(12.6, '0')", "\"12\"");
        assertEval("$formatInteger(-12.6, '0')", "\"-13\"");
        assertEval("$formatInteger(1234567, '#,##0')", "\"1,234,567\"");
        assertEval("$formatInteger(22, '0;o')", "\"22nd\"");
        assertEval("$formatInteger(28, 'a')", "\"ab\"");
    }

    @Test
    public void nonAsciiDecimalDigits() throws Exception {
        // the picture analyser used to recognise only ASCII digits
        assertEval("$formatInteger(12340, '###١')", "\"١٢٣٤٠\"");
        assertEval("$parseInteger('１２３', '#０')", "123");
        assertError("$formatInteger(12340, '##0０')", "same decimal group");
    }

    @Test
    public void largeValues() throws Exception {
        assertEval("$formatInteger(1234567890123, '#,##0')", "\"1,234,567,890,123\"");
        assertEval("$formatInteger(1e46, 'w')", "\"ten billion trillion trillion trillion\"");
        assertEval("$parseInteger('one trillion and one', 'w')", "1000000000001");
        assertEval("$parseInteger('ten billion trillion trillion trillion', 'w')", "1.0E46");
    }

    @Test
    public void parses() throws Exception {
        assertEval("$parseInteger('MCMLXXXIV', 'I')", "1984");
        assertEval("$parseInteger('Seven Hundred and Thirty-Third', 'Ww;o')", "733");
        assertEval("$parseInteger('1,234,567', '#,##0')", "1234567");
        assertEval("$parseInteger('FZPH', 'A')", "123456");
    }

    @Test
    public void contextAndUndefined() throws Exception {
        assertEval("n.$formatInteger('w')", "[\"one\",\"twenty-two\",\"three hundred and thirty-three\"]");
        assertEval("s.$parseInteger('w')", "[1,22]");
        assertEval("12 ~> $formatInteger('0;o')", "\"12th\"");
        assertNull(eval("$formatInteger(nothing, '0')"));
        assertNull(eval("$parseInteger(nothing, '0')"));
    }

    @Test
    public void separatorsOnShortNumbers() throws Exception {
        // deliberate difference from jsonata.js 1.8.4, which drops digits here (",:34")
        assertEval("$formatInteger(1234, '#:###,##0')", "\"1,234\"");
        assertEval("$formatInteger(7, '#:###,##0')", "\"7\"");
        assertEval("$formatInteger(1234567890, '#:###,##0')", "\"1234:567,890\"");
    }

    @Test
    public void parseRemovesThePicturesSeparator() throws Exception {
        // deliberate difference from jsonata.js 1.8.4, which only removes ',' (-> 1)
        assertEval("$parseInteger('1.234', '#.##0')", "1234");
        assertEval("$parseInteger('1 234 567', '# ##0')", "1234567");
    }

    @Test
    public void errors() throws Exception {
        assertError("$formatInteger(123456, 'α')", "sequence starting with α");
        assertError("$parseInteger('50', '#')", "sequence starting with #");
        assertError("$parseInteger('xyz', 'w')", "xyz");
        assertError("$parseInteger('12a', '0')", "12a");
        assertError("$formatInteger('5', '0')", "Argument 1");
        assertError("$formatInteger(5, 5)", "Argument 2");
    }
}
