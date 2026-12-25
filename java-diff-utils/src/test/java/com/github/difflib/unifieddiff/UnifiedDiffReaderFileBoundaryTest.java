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

import com.github.difflib.patch.PatchFailedException;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import org.junit.jupiter.api.Test;

public class UnifiedDiffReaderFileBoundaryTest {

		@Test
		public void testParseHeaderOnlyFilesBeforeTextChange() throws IOException, PatchFailedException {
				UnifiedDiff diff = UnifiedDiffReader.parseUnifiedDiff(getClass().getResourceAsStream("header_only_files.diff"));

				assertThat(diff.getFiles()).hasSize(5);
				UnifiedDiffFile binary = diff.getFiles().get(0);
				assertThat(binary.getFromFile()).isEqualTo("a-image.bin");
				assertThat(binary.getToFile()).isEqualTo("a-image.bin");
				assertThat(binary.getBinaryEdited()).isEqualTo("a-image.bin");
				assertThat(binary.getPatch().getDeltas()).isEmpty();

				UnifiedDiffFile empty = diff.getFiles().get(1);
				assertThat(empty.getToFile()).isEqualTo("b-empty.txt");
				assertThat(empty.getNewFileMode()).isEqualTo("100644");
				assertThat(empty.getBinaryEdited()).isNull();
				assertThat(empty.getPatch().getDeltas()).isEmpty();

				UnifiedDiffFile mode = diff.getFiles().get(2);
				assertThat(mode.getFromFile()).isEqualTo("c-script.sh");
				assertThat(mode.getOldMode()).isEqualTo("100644");
				assertThat(mode.getNewMode()).isEqualTo("100755");
				assertThat(mode.getNewFileMode()).isNull();
				assertThat(mode.getPatch().getDeltas()).isEmpty();

				UnifiedDiffFile rename = diff.getFiles().get(3);
				assertThat(rename.getFromFile()).isEqualTo("d-old.txt");
				assertThat(rename.getToFile()).isEqualTo("e-renamed.txt");
				assertThat(rename.getSimilarityIndex()).isEqualTo(100);
				assertThat(rename.getRenameFrom()).isEqualTo("d-old.txt");
				assertThat(rename.getRenameTo()).isEqualTo("e-renamed.txt");
				assertThat(rename.getOldMode()).isNull();
				assertThat(rename.getPatch().getDeltas()).isEmpty();

				UnifiedDiffFile text = diff.getFiles().get(4);
				assertThat(text.getFromFile()).isEqualTo("z-text.txt");
				assertThat(text.getToFile()).isEqualTo("z-text.txt");
				assertThat(text.getBinaryEdited()).isNull();
				assertThat(text.getNewFileMode()).isNull();
				assertThat(text.getNewMode()).isNull();
				assertThat(text.getRenameFrom()).isNull();
				assertThat(text.getPatch().applyTo(Collections.singletonList("old"))).containsExactly("new");
		}

		@Test
		public void testParseConsecutiveHeaderOnlyFilesAtEndOfDiff() throws IOException {
				String text = "diff --git a/first.sh b/first.sh\n"
								+ "old mode 100644\nnew mode 100755\n"
								+ "diff --git a/second.sh b/second.sh\n"
								+ "old mode 100755\nnew mode 100644\n";
				UnifiedDiff diff =
								UnifiedDiffReader.parseUnifiedDiff(new ByteArrayInputStream(text.getBytes(StandardCharsets.UTF_8)));

				assertThat(diff.getFiles()).hasSize(2);
				assertThat(diff.getFiles().get(0).getFromFile()).isEqualTo("first.sh");
				assertThat(diff.getFiles().get(0).getNewMode()).isEqualTo("100755");
				assertThat(diff.getFiles().get(1).getFromFile()).isEqualTo("second.sh");
				assertThat(diff.getFiles().get(1).getNewMode()).isEqualTo("100644");
				assertThat(diff.getFiles())
								.allSatisfy(file -> assertThat(file.getPatch().getDeltas()).isEmpty());
		}

		@Test
		public void testParseTextChangeBeforeHeaderOnlyAndBinaryFiles() throws IOException, PatchFailedException {
				String text = "diff --git a/text.txt b/text.txt\n"
								+ "--- a/text.txt\n+++ b/text.txt\n@@ -1 +1 @@\n-old\n+new\n"
								+ "diff --git a/script.sh b/script.sh\n"
								+ "old mode 100644\nnew mode 100755\n"
								+ "diff --git a/image.bin b/image.bin\n"
								+ "Binary files a/image.bin and b/image.bin differ\n";
				UnifiedDiff diff =
								UnifiedDiffReader.parseUnifiedDiff(new ByteArrayInputStream(text.getBytes(StandardCharsets.UTF_8)));

				assertThat(diff.getFiles()).hasSize(3);
				UnifiedDiffFile changed = diff.getFiles().get(0);
				assertThat(changed.getFromFile()).isEqualTo("text.txt");
				assertThat(changed.getNewMode()).isNull();
				assertThat(changed.getBinaryEdited()).isNull();
				assertThat(changed.getPatch().applyTo(Collections.singletonList("old"))).containsExactly("new");
				UnifiedDiffFile mode = diff.getFiles().get(1);
				assertThat(mode.getFromFile()).isEqualTo("script.sh");
				assertThat(mode.getNewMode()).isEqualTo("100755");
				assertThat(mode.getBinaryEdited()).isNull();
				assertThat(mode.getPatch().getDeltas()).isEmpty();
				UnifiedDiffFile binary = diff.getFiles().get(2);
				assertThat(binary.getFromFile()).isEqualTo("image.bin");
				assertThat(binary.getBinaryEdited()).isEqualTo("image.bin");
				assertThat(binary.getNewMode()).isNull();
				assertThat(binary.getPatch().getDeltas()).isEmpty();
		}

		@Test
		public void testParseGitBinaryPatches() throws IOException, PatchFailedException {
				// written by git diff --binary
				UnifiedDiff diff = parse("diff --git a/edited.bin b/edited.bin\n"
								+ "index 0a5f8a1..d5b9b1c 100644\n"
								+ "GIT binary patch\n"
								+ "literal 12\nTcmb2|=8rlq=V)eTY-(m`1Oxyd\n\n"
								+ "literal 12\nTcmb2|=GAWIVq|D+VPR=*1Oxyd\n\n"
								+ "diff --git a/new.bin b/new.bin\n"
								+ "new file mode 100644\n"
								+ "index 0000000..0a5f8a1\n"
								+ "GIT binary patch\n"
								+ "literal 12\nTcmb2|=GAWIVq|D+VPR=*1Oxyd\n\n"
								+ "literal 0\nHcmV?d00001\n\n"
								+ "diff --git a/old.bin b/old.bin\n"
								+ "deleted file mode 100644\n"
								+ "index 0a5f8a1..0000000\n"
								+ "GIT binary patch\n"
								+ "literal 0\nHcmV?d00001\n\n"
								+ "literal 12\nTcmb2|=GAWIVq|D+VPR=*1Oxyd\n\n"
								+ "diff --git a/text.txt b/text.txt\n"
								+ "index 3367afd..3e75765 100644\n"
								+ "--- a/text.txt\n+++ b/text.txt\n@@ -1 +1 @@\n-old\n+new\n");

				assertThat(diff.getFiles())
								.extracting(UnifiedDiffFile::getToFile)
								.containsExactly("edited.bin", "new.bin", "old.bin", "text.txt");
				assertThat(diff.getFiles().get(0).getBinaryEdited()).isEqualTo("edited.bin");
				assertThat(diff.getFiles().get(1).getBinaryAdded()).isEqualTo("new.bin");
				assertThat(diff.getFiles().get(2).getBinaryDeleted()).isEqualTo("old.bin");
				assertThat(diff.getFiles().get(3).getPatch().applyTo(Collections.singletonList("old")))
								.containsExactly("new");
		}

		@Test
		public void testParseBinaryFilesWithoutPrefixOrWithQuotedNames() throws IOException {
				UnifiedDiff diff = parse("diff --git image.bin image.bin\n"
								+ "index 0a5f8a1..d5b9b1c 100644\n"
								+ "Binary files image.bin and image.bin differ\n"
								+ "diff --git \"a/\\303\\274.bin\" \"b/\\303\\274.bin\"\n"
								+ "new file mode 100644\n"
								+ "index 0000000..d5b9b1c\n"
								+ "Binary files /dev/null and \"b/\\303\\274.bin\" differ\n"
								+ "diff --git old.bin old.bin\n"
								+ "deleted file mode 100644\n"
								+ "index d5b9b1c..0000000\n"
								+ "Binary files old.bin and /dev/null differ\n");

				assertThat(diff.getFiles()).hasSize(3);
				assertThat(diff.getFiles().get(0).getBinaryEdited()).isEqualTo("image.bin");
				assertThat(diff.getFiles().get(1).getBinaryAdded())
								.isEqualTo(diff.getFiles().get(1).getToFile());
				assertThat(diff.getFiles().get(2).getBinaryDeleted()).isEqualTo("old.bin");
		}

		@Test
		public void testParseSignatureAfterHeaderOnlyFile() throws IOException {
				// written by git format-patch
				UnifiedDiff diff = parse("From 0a5f8a1 Mon Sep 17 00:00:00 2001\nSubject: [PATCH] rename\n\n---\n"
								+ " a.txt => c.txt | 0\n 1 file changed, 0 insertions(+), 0 deletions(-)\n\n"
								+ "diff --git a/a.txt b/c.txt\nsimilarity index 100%\nrename from a.txt\nrename to c.txt\n"
								+ "-- \n2.54.0\n\n");

				assertThat(diff.getFiles()).hasSize(1);
				assertThat(diff.getFiles().get(0).getRenameTo()).isEqualTo("c.txt");
				assertThat(diff.getTail()).startsWith("2.54.0");
		}

		@Test
		public void testParseCommitAfterHeaderOnlyFile() throws IOException, PatchFailedException {
				// written by git log -p -B
				UnifiedDiff diff = parse("commit d5b9b1c\n\n    mode\n\n"
								+ "diff --git a/run.sh b/run.sh\nold mode 100644\nnew mode 100755\n"
								+ "\ncommit 0a5f8a1\n\n    rewrite\n\n"
								+ "diff --git a/text.txt b/text.txt\ndissimilarity index 100%\nindex 3367afd..3e75765 100644\n"
								+ "--- a/text.txt\n+++ b/text.txt\n@@ -1 +1 @@\n-old\n+new\n");

				assertThat(diff.getFiles()).extracting(UnifiedDiffFile::getToFile).containsExactly("run.sh", "text.txt");
				assertThat(diff.getFiles().get(0).getNewMode()).isEqualTo("100755");
				assertThat(diff.getFiles().get(1).getPatch().applyTo(Collections.singletonList("old")))
								.containsExactly("new");
		}

		private static UnifiedDiff parse(String text) throws IOException {
				return UnifiedDiffReader.parseUnifiedDiff(new ByteArrayInputStream(text.getBytes(StandardCharsets.UTF_8)));
		}
}
