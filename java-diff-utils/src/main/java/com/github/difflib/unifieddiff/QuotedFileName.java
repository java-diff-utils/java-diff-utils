/*
 * Copyright 2026 java-diff-utils.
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
package com.github.difflib.unifieddiff;

import java.io.ByteArrayOutputStream;
import java.nio.ByteBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.StandardCharsets;

/**
 * Git and GNU diff write a file name with special characters in double quotes and with the escapes
 * of a C string, for example {@code "a/gr\303\274n.txt"}. By default, git does this for all names
 * that are not plain ASCII.
 */
final class QuotedFileName {

		private static final String ESCAPES = "abtnvfr\"\\";
		private static final String ESCAPED = "\u0007\b\t\n\u000b\f\r\"\\";

		/**
		 * Returns the index of the quote that ends the quoted name.
		 *
		 * @param line the line with the name
		 * @param start the index of the quote that starts the name
		 * @return the index, or -1 if the name has no end
		 */
		static int endOf(String line, int start) {
				for (int i = start + 1; i < line.length(); i++) {
						if (line.charAt(i) == '\\') {
								i++;
						} else if (line.charAt(i) == '"') {
								return i;
						}
				}
				return -1;
		}

		/**
		 * Removes the quotes and escapes of a file name.
		 *
		 * @param name the file name as it is in the diff
		 * @return the file name, unchanged if it is not a valid quoted name
		 */
		static String decode(String name) {
				if (!name.startsWith("\"") || endOf(name, 0) != name.length() - 1) {
						return name;
				}
				// an octal escape is one byte of the name, not one character
				byte[] quoted = name.getBytes(StandardCharsets.UTF_8);
				ByteArrayOutputStream decoded = new ByteArrayOutputStream(quoted.length);
				for (int i = 1; i < quoted.length - 1; i++) {
						if (quoted[i] != '\\') {
								decoded.write(quoted[i]);
								continue;
						}
						i++;
						int escape = ESCAPES.indexOf(quoted[i]);
						if (escape >= 0) {
								decoded.write(ESCAPED.charAt(escape));
						} else if (quoted[i] <= '3' && isOctal(quoted[i]) && isOctal(quoted[i + 1]) && isOctal(quoted[i + 2])) {
								decoded.write((quoted[i] - '0') << 6 | (quoted[i + 1] - '0') << 3 | (quoted[i + 2] - '0'));
								i += 2;
						} else {
								return name;
						}
				}
				try {
						return StandardCharsets.UTF_8
										.newDecoder()
										.decode(ByteBuffer.wrap(decoded.toByteArray()))
										.toString();
				} catch (CharacterCodingException ex) {
						return name;
				}
		}

		private static boolean isOctal(byte digit) {
				return digit >= '0' && digit <= '7';
		}

		/**
		 * Quotes a file name that could not be read again without it.
		 *
		 * @param name the file name
		 * @return the file name as it should be in the diff
		 */
		static String encode(String name) {
				if (!name.startsWith("\"") && name.equals(name.trim()) && name.chars().noneMatch(QuotedFileName::isControl)) {
						return name;
				}
				StringBuilder quoted = new StringBuilder("\"");
				for (char c : name.toCharArray()) {
						int escape = ESCAPED.indexOf(c);
						if (escape >= 0) {
								quoted.append('\\').append(ESCAPES.charAt(escape));
						} else if (isControl(c)) {
								quoted.append(String.format("\\%03o", (int) c));
						} else {
								quoted.append(c);
						}
				}
				return quoted.append('"').toString();
		}

		private static boolean isControl(int c) {
				return c < ' ' || c == 0x7f;
		}

		private QuotedFileName() {}
}
