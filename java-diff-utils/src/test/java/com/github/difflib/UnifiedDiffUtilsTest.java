package com.github.difflib;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.lang.reflect.Method;
import java.util.Map;
import org.junit.jupiter.api.Test;

public class UnifiedDiffUtilsTest {

		@SuppressWarnings("unchecked")
		private static Map<String, Integer> invokeGetRowMap(String header) throws Exception {
				Method method = UnifiedDiffUtils.class.getDeclaredMethod("getRowMap", String.class);
				method.setAccessible(true);
				return (Map<String, Integer>) method.invoke(null, header);
		}

		@Test
		public void testGetRowMapParsesRevisedRangeIndependently() throws Exception {
				Map<String, Integer> map = invokeGetRowMap("@@ -10,2 +20,5 @@");
				assertEquals(10, map.get("orgRow"));
				assertEquals(2, map.get("orgDel"));
				assertEquals(20, map.get("revRow"));
				assertEquals(5, map.get("revAdd"));
		}

		@Test
		public void testGetRowMapWithoutCount() throws Exception {
				Map<String, Integer> origMissingCount = invokeGetRowMap("@@ -1 +1,2 @@");
				assertEquals(1, origMissingCount.get("orgRow"));
				assertEquals(1, origMissingCount.get("orgDel"));
				assertEquals(1, origMissingCount.get("revRow"));
				assertEquals(2, origMissingCount.get("revAdd"));

				Map<String, Integer> revMissingCount = invokeGetRowMap("@@ -1,2 +1 @@");
				assertEquals(1, revMissingCount.get("orgRow"));
				assertEquals(2, revMissingCount.get("orgDel"));
				assertEquals(1, revMissingCount.get("revRow"));
				assertEquals(1, revMissingCount.get("revAdd"));

				Map<String, Integer> bothMissingCount = invokeGetRowMap("@@ -3 +5 @@");
				assertEquals(3, bothMissingCount.get("orgRow"));
				assertEquals(1, bothMissingCount.get("orgDel"));
				assertEquals(5, bothMissingCount.get("revRow"));
				assertEquals(1, bothMissingCount.get("revAdd"));
		}
}
