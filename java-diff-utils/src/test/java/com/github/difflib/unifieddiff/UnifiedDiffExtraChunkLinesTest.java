package com.github.difflib.unifieddiff;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.github.difflib.UnifiedDiffUtils;
import com.github.difflib.patch.Patch;
import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import org.junit.jupiter.api.Test;

public class UnifiedDiffExtraChunkLinesTest {

		private static final String EXTRA_LINES =
						"--- a/f.txt\n" + "+++ b/f.txt\n" + "@@ -1,1 +1,1 @@\n" + "-old\n" + "+new\n" + "-secret\n" + "+pwned\n";

		@Test
		public void readerRejectsDataLinesBeyondTheChunkCounts() {
				assertThatThrownBy(() -> UnifiedDiffReader.parseUnifiedDiff(
												new ByteArrayInputStream(EXTRA_LINES.getBytes(StandardCharsets.UTF_8))))
								.isInstanceOf(UnifiedDiffParserException.class)
								.hasMessageContaining("data line outside a chunk");
		}

		@Test
		public void readerRejectsDataLinesBeyondTheChunkCountsAfterABlankLine() {
				String text = EXTRA_LINES.replace("-secret", "\n-secret");
				assertThatThrownBy(() -> UnifiedDiffReader.parseUnifiedDiff(
												new ByteArrayInputStream(text.getBytes(StandardCharsets.UTF_8))))
								.isInstanceOf(UnifiedDiffParserException.class)
								.hasMessageContaining("data line outside a chunk");
		}

		@Test
		public void utilsDoesNotApplyDataLinesBeyondTheChunkCounts() throws Exception {
				Patch<String> patch = UnifiedDiffUtils.parseUnifiedDiff(Arrays.asList(EXTRA_LINES.split("\n")));
				assertThat(patch.applyTo(Arrays.asList("old", "secret"))).containsExactly("new", "secret");
		}

		@Test
		public void wellFormedDiffStillParsesInBothParsers() throws Exception {
				String text = "--- a/f.txt\n+++ b/f.txt\n@@ -1,1 +1,1 @@\n-old\n+new\n";
				UnifiedDiff diff =
								UnifiedDiffReader.parseUnifiedDiff(new ByteArrayInputStream(text.getBytes(StandardCharsets.UTF_8)));
				assertThat(diff.getFiles().get(0).getPatch().applyTo(Arrays.asList("old")))
								.containsExactly("new");
				assertThat(UnifiedDiffUtils.parseUnifiedDiff(Arrays.asList(text.split("\n")))
												.applyTo(Arrays.asList("old")))
								.containsExactly("new");
		}

		@Test
		public void preambleBeforeTheFirstFileMayContainPlusAndMinusLines() throws Exception {
				String text = "commit message\n- a bullet\n+ another bullet\n"
								+ "--- a/f.txt\n+++ b/f.txt\n@@ -1,1 +1,1 @@\n-old\n+new\n";
				UnifiedDiff diff =
								UnifiedDiffReader.parseUnifiedDiff(new ByteArrayInputStream(text.getBytes(StandardCharsets.UTF_8)));
				assertThat(diff.getFiles()).hasSize(1);
				assertThat(diff.getFiles().get(0).getPatch().applyTo(Arrays.asList("old")))
								.containsExactly("new");
		}

		@Test
		public void secondFileAndSecondChunkStillParse() throws Exception {
				String text = "--- a/f.txt\n+++ b/f.txt\n@@ -1,1 +1,1 @@\n-old\n+new\n"
								+ "@@ -3,1 +3,1 @@\n-three\n+THREE\n"
								+ "--- a/g.txt\n+++ b/g.txt\n@@ -1,1 +1,1 @@\n-x\n+y\n";
				UnifiedDiff diff =
								UnifiedDiffReader.parseUnifiedDiff(new ByteArrayInputStream(text.getBytes(StandardCharsets.UTF_8)));
				assertThat(diff.getFiles()).hasSize(2);
				assertThat(diff.getFiles().get(0).getPatch().applyTo(Arrays.asList("old", "two", "three")))
								.containsExactly("new", "two", "THREE");
				assertThat(diff.getFiles().get(1).getPatch().applyTo(Arrays.asList("x")))
								.containsExactly("y");
		}
}
