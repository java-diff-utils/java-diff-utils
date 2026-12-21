/*
 * Copyright 2009-2017 java-diff-utils.
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package com.github.difflib.text;

import static java.util.stream.Collectors.toList;

import java.util.List;

final class StringUtils {

		private static final String LINE_BREAK = "<br/>";

		/**
		 * The longest HTML character reference, <code>&amp;CounterClockwiseContourIntegral;</code>,
		 * bounds the search for a reference around a break point.
		 */
		private static final int MAX_CHARACTER_REFERENCE_LENGTH = 33;

		/**
		 * Replaces the HTML meta characters <code>&lt;</code>, <code>&gt;</code>,
		 * <code>&quot;</code> and <code>'</code> with their entities.
		 *
		 * @param str
		 * @return str with its HTML meta characters escaped.
		 */
		public static String htmlEntites(String str) {
				return str.replace("<", "&lt;")
								.replace(">", "&gt;")
								.replace("\"", "&quot;")
								.replace("'", "&#39;");
		}

		public static String normalize(String str) {
				return htmlEntites(str).replace("\t", "    ");
		}

		public static List<String> wrapText(List<String> list, int columnWidth) {
				return list.stream().map(line -> wrapText(line, columnWidth)).collect(toList());
		}

		/**
		 * Wrap the text with the given column width
		 *
		 * @param line the text
		 * @param columnWidth the given column
		 * @return the wrapped text
		 */
		public static String wrapText(String line, int columnWidth) {
				if (columnWidth < 0) {
						throw new IllegalArgumentException("columnWidth may not be less 0");
				}
				if (columnWidth == 0) {
						return line;
				}
				int length = line.length();
				int delimiter = LINE_BREAK.length();
				int widthIndex = columnWidth;

				StringBuilder b = new StringBuilder(line);

				int referenceShift = 0;
				for (int count = 0; length > widthIndex; count++) {
						int breakPoint = widthIndex + delimiter * count + referenceShift;
						if (breakPoint >= b.length()) {
								break;
						}
						int afterReference = endOfSplitCharacterReference(b, breakPoint);
						if (afterReference > breakPoint) {
								// Shift a breakpoint that would split a character reference of a normalized line.
								referenceShift += afterReference - breakPoint;
								breakPoint = afterReference;
								if (breakPoint >= b.length()) {
										break;
								}
						}
						if (Character.isHighSurrogate(b.charAt(breakPoint - 1)) && Character.isLowSurrogate(b.charAt(breakPoint))) {
								// Shift a breakpoint that would split a supplemental code-point.
								breakPoint += 1;
								if (breakPoint == b.length()) {
										// Break before instead of after if this is the last code-point.
										breakPoint -= 2;
								}
						}
						b.insert(breakPoint, LINE_BREAK);
						widthIndex += columnWidth;
				}

				return b.toString();
		}

		/**
		 * The index behind the HTML character reference that a break at the given point would
		 * split, or the break point itself when the break does not fall inside one.
		 */
		private static int endOfSplitCharacterReference(CharSequence text, int breakPoint) {
				int limit = Math.max(0, breakPoint - MAX_CHARACTER_REFERENCE_LENGTH);
				int ampersand = breakPoint - 1;
				while (ampersand >= limit && isCharacterReferenceName(text.charAt(ampersand))) {
						ampersand--;
				}
				if (ampersand < limit || text.charAt(ampersand) != '&') {
						return breakPoint;
				}
				for (int i = breakPoint; i < text.length() && i - ampersand < MAX_CHARACTER_REFERENCE_LENGTH; i++) {
						char c = text.charAt(i);
						if (c == ';') {
								return i + 1;
						}
						if (!isCharacterReferenceName(c)) {
								break;
						}
				}
				return breakPoint;
		}

		private static boolean isCharacterReferenceName(char c) {
				if (c == '#') {
						return true;
				}
				return c >= '0' && c <= '9' || c >= 'A' && c <= 'Z' || c >= 'a' && c <= 'z';
		}

		private StringUtils() {}
}
