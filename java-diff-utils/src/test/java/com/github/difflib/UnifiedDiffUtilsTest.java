package com.github.difflib;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

public class UnifiedDiffUtilsTest {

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

		@Test
		public void testGenerateOriginalAndDiffWithDeletedLine() {
				List<String> result =
								UnifiedDiffUtils.generateOriginalAndDiff(Arrays.asList("a", "b", "c"), Arrays.asList("a", "c"));
				assertEquals(
								Arrays.asList("--- original", "+++ revised", "@@ -0,0 +0,0 @@", " a", "@@ -2,1 +1,0 @@", "-b", " c"),
								result);
		}

		@Test
		public void testGenerateOriginalAndDiffWithInsertedLine() {
				List<String> result = UnifiedDiffUtils.generateOriginalAndDiff(
								Arrays.asList("a", "b", "c"), Arrays.asList("a", "b", "x", "c"));
				assertEquals(
								Arrays.asList(
												"--- original", "+++ revised", "@@ -0,0 +0,0 @@", " a", " b", "@@ -2,0 +3,1 @@", "+x", " c"),
								result);
		}

		@Test
		public void testGenerateOriginalAndDiffWithLineInsertedAfterFirstLine() {
				List<String> result =
								UnifiedDiffUtils.generateOriginalAndDiff(Arrays.asList("a", "b"), Arrays.asList("a", "x", "b"));
				assertEquals(
								Arrays.asList("--- original", "+++ revised", "@@ -0,0 +0,0 @@", " a", "@@ -1,0 +2,1 @@", "+x", " b"),
								result);
		}

		@Test
		public void testGenerateOriginalAndDiffWithLinesBetweenHunks() {
				List<String> result = UnifiedDiffUtils.generateOriginalAndDiff(
								Arrays.asList("a", "b", "c", "d"), Arrays.asList("b", "c", "x"));
				assertEquals(
								Arrays.asList(
												"--- original",
												"+++ revised",
												"@@ -1,1 +0,0 @@",
												"-a",
												" b",
												" c",
												"@@ -4,1 +3,1 @@",
												"-d",
												"+x"),
								result);
		}

		@Test
		public void testGenerateOriginalAndDiffShowsBothFiles() {
				List<List<String>> files = filesOfUpToFourLines();
				for (List<String> original : files) {
						for (List<String> revised : files) {
								List<String> result = UnifiedDiffUtils.generateOriginalAndDiff(original, revised);
								List<String> shownOriginal = new ArrayList<>();
								List<String> shownRevised = new ArrayList<>();
								for (String line : result.subList(2, result.size())) {
										if (line.startsWith("@@")) {
												continue;
										}
										if (!line.startsWith("+")) {
												shownOriginal.add(line.substring(1));
										}
										if (!line.startsWith("-")) {
												shownRevised.add(line.substring(1));
										}
								}
								assertEquals(original, shownOriginal, () -> original + " -> " + revised + ": " + result);
								assertEquals(revised, shownRevised, () -> original + " -> " + revised + ": " + result);
						}
				}
		}

		private static List<List<String>> filesOfUpToFourLines() {
				List<List<String>> files = new ArrayList<>();
				files.add(new ArrayList<>());
				for (int i = 0; i < files.size(); i++) {
						List<String> file = files.get(i);
						if (file.size() < 4) {
								for (String line : Arrays.asList("a", "b", "c")) {
										List<String> longer = new ArrayList<>(file);
										longer.add(line);
										files.add(longer);
								}
						}
				}
				return files;
		}
}
