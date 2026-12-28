package com.github.difflib;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.github.difflib.patch.Patch;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

public class UnifiedDiffUtilsTest {

		@ParameterizedTest
		@ValueSource(ints = {0, 1, 3})
		public void testIgnoreEqualDeltas(int contextSize) {
				List<String> original = Arrays.asList("a", "b", "c", "d", "e", "f");
				List<String> revised = Arrays.asList("a", "b", "C", "d", "e", "f");
				Patch<String> patch = DiffUtils.diff(original, revised, true);
				int deltaCount = patch.getDeltas().size();

				List<String> lines = UnifiedDiffUtils.generateUnifiedDiff("old", "new", original, patch, contextSize);
				assertEquals(
								UnifiedDiffUtils.generateUnifiedDiff(
												"old", "new", original, DiffUtils.diff(original, revised, false), contextSize),
								lines);
				assertEquals(deltaCount, patch.getDeltas().size());
				if (contextSize == 1) {
						assertEquals(Arrays.asList("--- old", "+++ new", "@@ -2,3 +2,3 @@", " b", "-c", "+C", " d"), lines);
				}
		}

		@Test
		public void testEqualDeltasDoNotJoinHunks() {
				List<String> original = Arrays.asList("a", "b", "c", "d", "e", "f", "g");
				List<String> revised = Arrays.asList("a", "B", "c", "d", "e", "F", "g");
				Patch<String> patch = DiffUtils.diff(original, revised, true);

				List<String> lines = UnifiedDiffUtils.generateUnifiedDiff("old", "new", original, patch, 1);
				assertEquals(2, lines.stream().filter(line -> line.startsWith("@@")).count());
				assertEquals(
								UnifiedDiffUtils.generateUnifiedDiff(
												"old", "new", original, DiffUtils.diff(original, revised, false), 1),
								lines);
		}

		@Test
		public void testOnlyEqualDeltasProduceNoOutput() {
				List<String> original = Collections.singletonList("same");
				Patch<String> patch = DiffUtils.diff(original, original, true);

				assertEquals(Collections.emptyList(), UnifiedDiffUtils.generateUnifiedDiff("old", "new", original, patch, 1));
				assertEquals(1, patch.getDeltas().size());
		}

		@Test
		public void testGetRowMapParsesRevisedRangeIndependently() {
				Map<String, Integer> map = UnifiedDiffUtils.getRowMap("@@ -10,2 +20,5 @@");
				assertEquals(10, map.get("orgRow"));
				assertEquals(2, map.get("orgDel"));
				assertEquals(20, map.get("revRow"));
				assertEquals(5, map.get("revAdd"));
		}

		@Test
		public void testGetRowMapWithoutCount() {
				Map<String, Integer> origMissingCount = UnifiedDiffUtils.getRowMap("@@ -1 +1,2 @@");
				assertEquals(1, origMissingCount.get("orgRow"));
				assertEquals(1, origMissingCount.get("orgDel"));
				assertEquals(1, origMissingCount.get("revRow"));
				assertEquals(2, origMissingCount.get("revAdd"));

				Map<String, Integer> revMissingCount = UnifiedDiffUtils.getRowMap("@@ -1,2 +1 @@");
				assertEquals(1, revMissingCount.get("orgRow"));
				assertEquals(2, revMissingCount.get("orgDel"));
				assertEquals(1, revMissingCount.get("revRow"));
				assertEquals(1, revMissingCount.get("revAdd"));

				Map<String, Integer> bothMissingCount = UnifiedDiffUtils.getRowMap("@@ -3 +5 @@");
				assertEquals(3, bothMissingCount.get("orgRow"));
				assertEquals(1, bothMissingCount.get("orgDel"));
				assertEquals(5, bothMissingCount.get("revRow"));
				assertEquals(1, bothMissingCount.get("revAdd"));
		}
}
