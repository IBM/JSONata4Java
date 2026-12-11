/**
 * (c) Copyright 2018, 2019 IBM Corporation
 * 1 New Orchard Road,
 * Armonk, New York, 10504-1722
 * United States
 * +1 914 499 1900
 * support: Nathaniel Mills wnm3@us.ibm.com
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

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * The default {@link RegexPattern} implementation, backed by
 * {@link java.util.regex.Pattern}. Reproduces the exact behavior JSONata4Java
 * used prior to the introduction of the pluggable {@link RegexEngine} hook.
 */
public final class JdkRegexPattern implements RegexPattern {

    private final Pattern pattern;

    public JdkRegexPattern(String regexPattern, RegexFlags flags) {
        int javaFlags = 0;
        if (flags.isCaseInsensitive()) {
            javaFlags |= Pattern.CASE_INSENSITIVE;
        }
        if (flags.isMultiline()) {
            javaFlags |= Pattern.MULTILINE;
        }
        this.pattern = Pattern.compile(regexPattern, javaFlags);
    }

    @Override
    public boolean test(String input) {
        return pattern.matcher(RegexTimeout.guard(input)).find();
    }

    @Override
    public Optional<RegexMatch> findFirst(String input, int fromIndex) {
        if (fromIndex < 0 || fromIndex > input.length()) {
            return Optional.empty();
        }
        Matcher matcher = pattern.matcher(RegexTimeout.guard(input));
        if (!matcher.find(fromIndex)) {
            return Optional.empty();
        }
        return Optional.of(toRegexMatch(matcher));
    }

    @Override
    public List<RegexMatch> findAll(String input) {
        List<RegexMatch> matches = new ArrayList<>();
        Matcher matcher = pattern.matcher(RegexTimeout.guard(input));
        while (matcher.find()) {
            matches.add(toRegexMatch(matcher));
        }
        return matches;
    }

    @Override
    public String[] split(String input) {
        return pattern.split(RegexTimeout.guard(input));
    }

    private static RegexMatch toRegexMatch(Matcher matcher) {
        List<String> groups = new ArrayList<>();
        int groupCount = matcher.groupCount();
        for (int i = 1; i <= groupCount; i++) {
            groups.add(matcher.group(i));
        }
        return new RegexMatch(matcher.group(), matcher.start(), groups);
    }
}
