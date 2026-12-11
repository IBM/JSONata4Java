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

package com.api.jsonata4java.expressions.regex;

import com.api.jsonata4java.expressions.EvaluateRuntimeException;
import com.api.jsonata4java.expressions.utils.Constants;

/**
 * Lets regular expression matching honour the evaluation timeout.
 * <p>
 * A single java.util.regex match can backtrack for a very long time, and the
 * evaluation timeout is otherwise only checked between evaluation steps. While
 * an evaluation with a timeout is running, {@code ExpressionsVisitor} records
 * its deadline here for the current thread; {@link #guard(CharSequence)} wraps a
 * match input so that reading it fails once the deadline has passed, which
 * stops a runaway match.
 * <p>
 * {@link JdkRegexPattern} guards its inputs. A custom {@link RegexEngine} can do
 * the same by matching against {@code RegexTimeout.guard(input)}.
 */
public final class RegexTimeout {

    private static final ThreadLocal<Long> DEADLINE = new ThreadLocal<>();

    private RegexTimeout() {
    }

    /**
     * Sets the deadline for the current thread.
     *
     * @param deadlineMillis the deadline, in {@link System#currentTimeMillis()} terms
     * @return the previous deadline (null if none), to pass to {@link #restoreDeadline(Long)}
     */
    public static Long setDeadline(long deadlineMillis) {
        Long previous = DEADLINE.get();
        DEADLINE.set(deadlineMillis);
        return previous;
    }

    /**
     * Restores the deadline that {@link #setDeadline(long)} replaced.
     *
     * @param previous the value setDeadline returned
     */
    public static void restoreDeadline(Long previous) {
        if (previous == null) {
            DEADLINE.remove();
        } else {
            DEADLINE.set(previous);
        }
    }

    /**
     * @param input the text to match against
     * @return the input itself if no deadline is set for the current thread,
     *         otherwise a view of it that throws an {@link EvaluateRuntimeException}
     *         when read after the deadline
     */
    public static CharSequence guard(CharSequence input) {
        Long deadline = DEADLINE.get();
        return deadline == null ? input : new DeadlineCharSequence(input, deadline);
    }

    private static final class DeadlineCharSequence implements CharSequence {

        // check the clock once every 1024 reads
        private static final int CHECK_MASK = 0x3FF;

        private final CharSequence text;
        private final long deadline;
        private int reads;

        DeadlineCharSequence(CharSequence text, long deadline) {
            this.text = text;
            this.deadline = deadline;
        }

        @Override
        public char charAt(int index) {
            if ((++reads & CHECK_MASK) == 0 && System.currentTimeMillis() > deadline) {
                throw new EvaluateRuntimeException(Constants.ERR_MSG_EVALUATION_TIMEOUT);
            }
            return text.charAt(index);
        }

        @Override
        public int length() {
            return text.length();
        }

        @Override
        public CharSequence subSequence(int start, int end) {
            // used to extract matched text, not for matching
            return text.subSequence(start, end);
        }

        @Override
        public String toString() {
            return text.toString();
        }
    }
}
