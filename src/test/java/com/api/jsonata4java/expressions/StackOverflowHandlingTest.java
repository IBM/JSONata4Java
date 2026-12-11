package com.api.jsonata4java.expressions;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;
import org.junit.Test;
import com.api.jsonata4java.Expression;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.node.JsonNodeFactory;
import tools.jackson.databind.node.ObjectNode;

/**
 * Running out of stack while parsing or evaluating is reported as a
 * ParseException / EvaluateException (or EvaluateRuntimeException from
 * Expression), not as java.lang.StackOverflowError.
 */
public class StackOverflowHandlingTest {

    private static final ObjectMapper MAPPER = new ObjectMapper();

    private static final String RUNAWAY = "($f := function($n){ $f($n + 1) }; $f(0))";

    private static JsonNode deepData(int depth) {
        JsonNode node = JsonNodeFactory.instance.textNode("leaf");
        for (int i = 0; i < depth; i++) {
            ObjectNode parent = JsonNodeFactory.instance.objectNode();
            parent.set("a", node);
            node = parent;
        }
        return node;
    }

    @Test
    public void deeplyNestedExpressionIsAParseException() throws Exception {
        String nested = "[".repeat(20000) + "1" + "]".repeat(20000);
        try {
            Expressions.parse(nested);
            fail("expected a ParseException");
        } catch (ParseException e) {
            assertTrue(e.getMessage(), e.getMessage().contains("nested too deeply"));
        }
    }

    @Test
    public void runawayRecursionIsAnEvaluateException() throws Exception {
        Expressions e = Expressions.parse(RUNAWAY);
        try {
            e.evaluate(MAPPER.readTree("{}"));
            fail("expected an EvaluateException");
        } catch (EvaluateException ex) {
            assertTrue(ex.getMessage(), ex.getMessage().contains("Stack overflow"));
        }
    }

    @Test
    public void deeplyNestedDataIsAnEvaluateException() throws Exception {
        Expressions e = Expressions.parse("$count(**)");
        try {
            e.evaluate(deepData(50000), 60000, 1000);
            fail("expected an EvaluateException");
        } catch (EvaluateException ex) {
            assertTrue(ex.getMessage(), ex.getMessage().contains("Stack overflow"));
        }
    }

    @Test
    public void sharedExpressionsStillWorksAfterAStackOverflow() throws Exception {
        Expressions e = Expressions.parse("$count(**)");
        try {
            e.evaluate(deepData(50000));
            fail("expected an EvaluateException");
        } catch (EvaluateException ex) {
            // expected
        }
        JsonNode data = MAPPER.readTree("{\"a\":{\"b\":1}}");
        // same result as an Expressions object that never overflowed
        assertEquals(Expressions.parse("$count(**)").evaluate(data).toString(), e.evaluate(data).toString());
    }

    @Test
    public void expressionWrapperReportsAnEvaluateRuntimeException() throws Exception {
        Expression expr = Expression.jsonata(RUNAWAY);
        try {
            expr.evaluate(MAPPER.readTree("{}"));
            fail("expected an EvaluateRuntimeException");
        } catch (EvaluateRuntimeException ex) {
            assertTrue(ex.getMessage(), ex.getMessage().contains("Stack overflow"));
        }
    }
}
