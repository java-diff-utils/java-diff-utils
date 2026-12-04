package com.github.difflib;

import static org.junit.jupiter.api.Assertions.assertEquals;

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
}
