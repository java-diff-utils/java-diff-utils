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

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;

import com.github.difflib.DiffUtils;
import com.github.difflib.patch.Patch;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.StringWriter;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

public class QuotedFileNameTest {

		@Test
		public void testReadQuotedNames() throws IOException {
				UnifiedDiff diff = UnifiedDiffReader.parseUnifiedDiff(getClass().getResourceAsStream("quoted_file_names.diff"));

				assertThat(diff.getFiles())
								.extracting(UnifiedDiffFile::getFromFile, UnifiedDiffFile::getToFile)
								.containsExactly(
												tuple("größe 1.sh", "größe 1.sh"),
												tuple("grün.txt", "grün.txt"),
												tuple("vorlage ä.txt", "kopie ä.txt"),
												tuple("leer ü.txt", "/dev/null"),
												tuple("/dev/null", "tab\t\"q\"\\.txt"),
												tuple("日本.txt", "本日.txt"));
				assertThat(diff.getFiles().get(2).getCopyFrom()).isEqualTo("vorlage ä.txt");
				assertThat(diff.getFiles().get(2).getCopyTo()).isEqualTo("kopie ä.txt");
				assertThat(diff.getFiles().get(5).getRenameFrom()).isEqualTo("日本.txt");
				assertThat(diff.getFiles().get(5).getRenameTo()).isEqualTo("本日.txt");
		}

		@Test
		public void testParseFileNamesWithOneQuotedName() {
				assertThat(UnifiedDiffReader.parseFileNames("diff --git a/x.txt \"b/gr\\303\\274n 1.txt\""))
								.containsExactly("x.txt", "grün 1.txt");
				assertThat(UnifiedDiffReader.parseFileNames("diff --git \"a/\\\" \\\"\" b/x.txt"))
								.containsExactly("\" \"", "x.txt");
		}

		@Test
		public void testDecodeAllEscapes() {
				assertThat(QuotedFileName.decode("\"\\a\\b\\t\\n\\v\\f\\r\\\"\\\\\\001\\177é\\360\\237\\230\\200\""))
								.isEqualTo("\u0007\b\t\n\u000b\f\r\"\\\u0001\u007fé\ud83d\ude00");
		}

		@ParameterizedTest
		@ValueSource(
						strings = {
								"",
								"a",
								"\"",
								"\"a",
								"a\"",
								"\"a\"b\"",
								"\"a\\\"",
								"\"\\x\"",
								"\"\\1\"",
								"\"\\18\"",
								"\"\\400\"",
								"\"\\303\""
						})
		public void testDecodeKeepsNamesThatAreNotQuoted(String name) {
				assertThat(QuotedFileName.decode(name)).isEqualTo(name);
		}

		@ParameterizedTest
		@ValueSource(strings = {"a b.txt", "grün.txt", "dir\\a.txt", "it's \"a\".txt"})
		public void testWriteNameWithoutQuotes(String name) throws IOException {
				assertThat(write(name)).startsWith("--- " + name + "\n+++ " + name + "\n");
		}

		@ParameterizedTest
		@ValueSource(strings = {"tab\there", "line\nbreak \\", "\"a\"", " a ", "\u0001\u007f"})
		public void testReadWrittenName(String name) throws IOException {
				String text = write(name);
				UnifiedDiff diff =
								UnifiedDiffReader.parseUnifiedDiff(new ByteArrayInputStream(text.getBytes(StandardCharsets.UTF_8)));

				assertThat(text).startsWith("--- \"");
				assertThat(diff.getFiles())
								.extracting(UnifiedDiffFile::getFromFile, UnifiedDiffFile::getToFile)
								.containsExactly(tuple(name, name));
		}

		private static String write(String name) throws IOException {
				List<String> original = Collections.singletonList("old");
				Patch<String> patch = DiffUtils.diff(original, Collections.singletonList("new"));
				StringWriter writer = new StringWriter();
				UnifiedDiffWriter.write(
								UnifiedDiff.from(null, null, UnifiedDiffFile.from(name, name, patch)), file -> original, writer, 0);
				return writer.toString();
		}
}
