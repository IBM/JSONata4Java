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

import java.math.BigInteger;
import com.api.jsonata4java.expressions.EvaluateRuntimeException;
import com.api.jsonata4java.expressions.ExpressionsVisitor;
import com.api.jsonata4java.expressions.generated.MappingExpressionParser.Function_callContext;
import com.api.jsonata4java.expressions.utils.Constants;
import com.api.jsonata4java.expressions.utils.DateTimeUtils;
import com.api.jsonata4java.expressions.utils.FunctionUtils;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.node.DoubleNode;
import tools.jackson.databind.node.LongNode;

/**
 * From http://docs.jsonata.org/numeric-functions.html
 *
 * $parseInteger(string, picture)
 *
 * Parses the contents of the string parameter to an integer (as a JSON number)
 * using the format specified by the picture string. The picture string
 * parameter has the same format as $formatInteger.
 *
 * Examples
 *
 * $parseInteger("twelve thousand, four hundred and seventy-six", 'w') =&gt; 12476
 * $parseInteger('12,345,678', '#,##0') =&gt; 12345678
 */
public class ParseIntegerFunction extends FunctionBase {

    public static String ERR_BAD_CONTEXT = String.format(Constants.ERR_MSG_BAD_CONTEXT, Constants.FUNCTION_PARSE_INTEGER);
    public static String ERR_ARG1BADTYPE = String.format(Constants.ERR_MSG_ARG1_BAD_TYPE,
        Constants.FUNCTION_PARSE_INTEGER);
    public static String ERR_ARG2BADTYPE = String.format(Constants.ERR_MSG_ARG2_BAD_TYPE,
        Constants.FUNCTION_PARSE_INTEGER);

    private static final BigInteger LONG_MIN = BigInteger.valueOf(Long.MIN_VALUE);
    private static final BigInteger LONG_MAX = BigInteger.valueOf(Long.MAX_VALUE);

    public JsonNode invoke(ExpressionsVisitor expressionVisitor, Function_callContext ctx) {
        JsonNode argString = null;
        boolean useContext = FunctionUtils.useContextVariable(this, ctx, getSignature());
        int argCount = getArgumentCount(ctx);
        if (useContext) {
            argString = FunctionUtils.getContextVariable(expressionVisitor);
            if (argString != null && argString.isNull() == false) {
                argCount++;
            } else {
                useContext = false;
            }
        }

        if (argCount != 2) {
            throw new EvaluateRuntimeException(ERR_BAD_CONTEXT);
        }
        if (!useContext) {
            argString = FunctionUtils.getValuesListExpression(expressionVisitor, ctx, 0);
        }
        JsonNode picture = FunctionUtils.getValuesListExpression(expressionVisitor, ctx, useContext ? 0 : 1);

        if (argString == null) {
            // undefined in, undefined out
            return null;
        }
        if (!argString.isString()) {
            throw new EvaluateRuntimeException(ERR_ARG1BADTYPE);
        }
        if (picture == null || !picture.isString()) {
            throw new EvaluateRuntimeException(ERR_ARG2BADTYPE);
        }
        BigInteger result = DateTimeUtils.parseInteger(argString.asString(), picture.asString());
        if (result.compareTo(LONG_MIN) >= 0 && result.compareTo(LONG_MAX) <= 0) {
            return new LongNode(result.longValue());
        }
        // beyond long range: a JSON number, as jsonata.js would return
        return new DoubleNode(result.doubleValue());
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
        // accepts a string (or context variable) and a string, returns a number
        return "<s-s:n>";
    }
}
