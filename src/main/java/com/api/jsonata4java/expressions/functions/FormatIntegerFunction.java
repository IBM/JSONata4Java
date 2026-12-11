/**
 * (c) Copyright 2026 IBM Corporation
 * 1 New Orchard Road,
 * Armonk, New York, 10504-1722
 * United States
 * +1 914 499 1900
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *    http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 *
 */

package com.api.jsonata4java.expressions.functions;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.math.RoundingMode;
import com.api.jsonata4java.expressions.EvaluateRuntimeException;
import com.api.jsonata4java.expressions.ExpressionsVisitor;
import com.api.jsonata4java.expressions.generated.MappingExpressionParser.Function_callContext;
import com.api.jsonata4java.expressions.utils.Constants;
import com.api.jsonata4java.expressions.utils.DateTimeUtils;
import com.api.jsonata4java.expressions.utils.FunctionUtils;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.node.StringNode;

/**
 * From http://docs.jsonata.org/numeric-functions.html
 *
 * $formatInteger(number, picture)
 *
 * Casts the number to a string and formats it to an integer representation as
 * specified by the picture string. The behaviour of this function is consistent
 * with the two-argument version of the XPath/XQuery function fn:format-integer
 * as defined in the XPath F&amp;O 3.1 specification. The picture string parameter
 * defines how the number is formatted and has the same syntax as
 * fn:format-integer.
 *
 * Examples
 *
 * $formatInteger(2789, 'w') =&gt; "two thousand, seven hundred and eighty-nine"
 * $formatInteger(1999, 'I') =&gt; "MCMXCIX"
 */
public class FormatIntegerFunction extends FunctionBase {

    public static String ERR_BAD_CONTEXT = String.format(Constants.ERR_MSG_BAD_CONTEXT, Constants.FUNCTION_FORMAT_INTEGER);
    public static String ERR_ARG1BADTYPE = String.format(Constants.ERR_MSG_ARG1_BAD_TYPE,
        Constants.FUNCTION_FORMAT_INTEGER);
    public static String ERR_ARG2BADTYPE = String.format(Constants.ERR_MSG_ARG2_BAD_TYPE,
        Constants.FUNCTION_FORMAT_INTEGER);

    public JsonNode invoke(ExpressionsVisitor expressionVisitor, Function_callContext ctx) {
        JsonNode argNumber = null;
        boolean useContext = FunctionUtils.useContextVariable(this, ctx, getSignature());
        int argCount = getArgumentCount(ctx);
        if (useContext) {
            argNumber = FunctionUtils.getContextVariable(expressionVisitor);
            if (argNumber != null && argNumber.isNull() == false) {
                argCount++;
            } else {
                useContext = false;
            }
        }

        if (argCount != 2) {
            throw new EvaluateRuntimeException(ERR_BAD_CONTEXT);
        }
        if (!useContext) {
            argNumber = FunctionUtils.getValuesListExpression(expressionVisitor, ctx, 0);
        }
        JsonNode picture = FunctionUtils.getValuesListExpression(expressionVisitor, ctx, useContext ? 0 : 1);

        if (argNumber == null) {
            // undefined in, undefined out
            return null;
        }
        if (!argNumber.isNumber()) {
            throw new EvaluateRuntimeException(ERR_ARG1BADTYPE);
        }
        if (picture == null || !picture.isString()) {
            throw new EvaluateRuntimeException(ERR_ARG2BADTYPE);
        }
        return new StringNode(DateTimeUtils.formatInteger(floor(argNumber), picture.asString()));
    }

    /** Math.floor as in jsonata.js, without losing precision for large values. */
    static BigInteger floor(JsonNode number) {
        if (number.isIntegralNumber()) {
            return number.bigIntegerValue();
        }
        // BigDecimal.valueOf uses the shortest decimal representation of a double
        // (1e46 rather than its exact binary expansion), matching JavaScript
        BigDecimal value = number.isDouble() || number.isFloat() ? BigDecimal.valueOf(number.doubleValue())
            : number.decimalValue();
        return value.setScale(0, RoundingMode.FLOOR).toBigInteger();
    }

    @Override
    public int getMaxArgs() {
        return 2;
    }

    @Override
    public int getMinArgs() {
        return 1; // account for context variable
    }

    @Override
    public String getSignature() {
        // accepts a number (or context variable) and a string, returns a string
        return "<n-s:s>";
    }
}
