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
package com.api.jsonata4java.expressions.utils;

import com.api.jsonata4java.expressions.EvaluateRuntimeException;

/**
 * Limits on the size of values that an evaluation may create.
 * <p>
 * The maximum string length bounds the strings produced by the operations that
 * can grow a string without growing their input: concatenation ({@code &}),
 * {@code $join}, {@code $pad} and {@code $replace}. The default is the maximum
 * string length of the V8 JavaScript engine (2^29 - 24 characters), where
 * jsonata.js fails with "Invalid string length". Hosts that evaluate
 * expressions they do not trust can lower it with
 * {@link #setMaxStringLength(int)}, which applies to all evaluations in the JVM.
 */
public final class EvaluationLimits {

    /** The maximum string length of V8 on 64-bit platforms. */
    public static final int DEFAULT_MAX_STRING_LENGTH = (1 << 29) - 24;

    private static volatile int maxStringLength = DEFAULT_MAX_STRING_LENGTH;

    private EvaluationLimits() {
    }

    /**
     * @return the maximum length, in chars, of a string created by an evaluation
     */
    public static int getMaxStringLength() {
        return maxStringLength;
    }

    /**
     * Sets the maximum length, in chars, of a string created by an evaluation.
     *
     * @param max a positive number of chars
     */
    public static void setMaxStringLength(int max) {
        if (max <= 0) {
            throw new IllegalArgumentException("The maximum string length must be positive. Received " + max);
        }
        maxStringLength = max;
    }

    /**
     * @param length the length, in chars, of a string about to be created
     * @throws EvaluateRuntimeException if it is longer than the maximum string length
     */
    public static void checkStringLength(long length) {
        if (length > maxStringLength) {
            throw new EvaluateRuntimeException(String.format(Constants.ERR_MSG_STRING_TOO_LONG, length, maxStringLength));
        }
    }
}
