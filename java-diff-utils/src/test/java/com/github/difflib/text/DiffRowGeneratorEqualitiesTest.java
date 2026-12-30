package com.github.difflib.text;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.github.difflib.DiffUtils;
import com.github.difflib.patch.Patch;
import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.Test;

public class DiffRowGeneratorEqualitiesTest {

		@Test
		public void testDefaultEqualityProcessingLeavesTextUnchanged() {
				DiffRowGenerator generator =
								DiffRowGenerator.create().showInlineDiffs(false).build();

				List<DiffRow> rows = generator.generateDiffRows(Arrays.asList("hello world"), Arrays.asList("hello world"));

				assertEquals(1, rows.size());
				assertEquals("hello world", rows.get(0).getOldLine());
				assertEquals("hello world", rows.get(0).getNewLine());
				assertEquals(DiffRow.Tag.EQUAL, rows.get(0).getTag());
		}

		@Test
		public void testCustomEqualityProcessingIsApplied() {
				DiffRowGenerator generator = DiffRowGenerator.create()
								.showInlineDiffs(false)
								.processEqualities(text -> "[" + text + "]")
								.build();

				List<DiffRow> rows = generator.generateDiffRows(Arrays.asList("A", "B"), Arrays.asList("A", "B"));

				assertEquals(2, rows.size());
				assertEquals("[A]", rows.get(0).getOldLine());
				assertEquals("[B]", rows.get(1).getOldLine());
		}

		/**
		 * Verifies that processEqualities can be used to HTML-escape unchanged
		 * lines while still working together with the default HTML-oriented
		 * lineNormalizer.
		 */
		@Test
		public void testHtmlEscapingEqualitiesWorksWithDefaultNormalizer() {
				DiffRowGenerator generator = DiffRowGenerator.create()
								.showInlineDiffs(true)
								.inlineDiffByWord(true)
								.processEqualities(s -> s.replace("<", "&lt;").replace(">", "&gt;"))
								.build();

				// both lines are equal -> Tag.EQUAL, processEqualities is invoked
				List<DiffRow> rows = generator.generateDiffRows(Arrays.asList("hello <world>"), Arrays.asList("hello <world>"));

				DiffRow row = rows.get(0);

				assertTrue(row.getOldLine().contains("&lt;world&gt;"));
				assertTrue(row.getNewLine().contains("&lt;world&gt;"));
		}

		/**
		 * Ensures equalities are processed while inline diff markup is still
		 * present somewhere in the line.
		 */
		@Test
		public void testEqualitiesProcessedButInlineDiffStillPresent() {
				final DiffRowGenerator generator = DiffRowGenerator.create()
								.showInlineDiffs(true)
								.inlineDiffByWord(true)
								.processEqualities(s -> "(" + s + ")")
								.build();

				final List<DiffRow> rows =
								generator.generateDiffRows(Arrays.asList("hello world"), Arrays.asList("hello there"));

				final DiffRow row = rows.get(0);

				// Row must be CHANGE
				assertEquals(DiffRow.Tag.CHANGE, row.getTag());

				// Inline diff markup must appear
				assertTrue(
								row.getOldLine().contains("span") && row.getNewLine().contains("span"),
								"Expected inline <span> diff markup in old and new line");

				// Equalities inside CHANGE row must be wrapped by processEqualities
				assertTrue(
								row.getOldLine().startsWith("(hello)( )"), "Equal (unchanged) inline segment must have been processed");
		}

		@Test
		public void testEqualitiesProcessedWithinInlineDiffsWithMerging() {
				final DiffRowGenerator generator = DiffRowGenerator.create() //
								.mergeOriginalRevised(true) //
								.showInlineDiffs(true) //
								.inlineDiffByWord(true) //
								.lineNormalizer(String::toUpperCase) //
								.processDiffs(DiffRowGenerator.LINE_NORMALIZER_FOR_HTML) //
								.processEqualities(DiffRowGenerator.LINE_NORMALIZER_FOR_HTML) //
								.build();

				final List<DiffRow> rows = generator.generateDiffRows(
								Arrays.asList(
												"<hello> wor\"ld\nThe <quick> brown 'fox' jumps over the 'dog'.\nLorem ipsum >dolor< sit amet."),
								Arrays.asList(">bye< wor\"ld\nThe 'fox' jumps over the <lazy> 'dog'."));

				assertEquals(
								"<span class=\"editOldInline\">&lt;HELLO</span>&gt;<span class=\"editNewInline\">BYE&lt;</span> WOR&quot;LD",
								rows.get(0).getOldLine());
				assertEquals(
								"THE <span class=\"editOldInline\">&lt;QUICK&gt; BROWN </span>&#39;FOX&#39; JUMPS OVER THE <span class=\"editNewInline\">&lt;LAZY&gt; </span>&#39;DOG&#39;.",
								rows.get(1).getOldLine());
				assertEquals(
								"<span class=\"editOldInline\">LOREM IPSUM &gt;DOLOR&lt; SIT AMET.</span>",
								rows.get(2).getOldLine());
		}

		@Test
		public void testEqualitiesProcessedWithinInlineDiffsWithoutMerging() {
				final DiffRowGenerator generator = DiffRowGenerator.create() //
								.mergeOriginalRevised(false) //
								.showInlineDiffs(true) //
								.inlineDiffByWord(true) //
								.lineNormalizer(String::toUpperCase) //
								.processDiffs(DiffRowGenerator.LINE_NORMALIZER_FOR_HTML) //
								.processEqualities(DiffRowGenerator.LINE_NORMALIZER_FOR_HTML) //
								.build();

				final List<DiffRow> rows = generator.generateDiffRows(
								Arrays.asList(
												"<hello> wor\"ld\nThe <quick> brown 'fox' jumps over the 'dog'.\nLorem ipsum >dolor< sit amet."),
								Arrays.asList(">bye< wor\"ld\nThe 'fox' jumps over the <lazy> 'dog'."));

				assertEquals(
								"<span class=\"editOldInline\">&lt;HELLO</span>&gt; WOR&quot;LD",
								rows.get(0).getOldLine());
				assertEquals(
								"THE <span class=\"editOldInline\">&lt;QUICK&gt; BROWN </span>&#39;FOX&#39; JUMPS OVER THE &#39;DOG&#39;.",
								rows.get(1).getOldLine());
				assertEquals(
								"<span class=\"editOldInline\">LOREM IPSUM &gt;DOLOR&lt; SIT AMET.</span>",
								rows.get(2).getOldLine());

				assertEquals(
								"&gt;<span class=\"editNewInline\">BYE&lt;</span> WOR&quot;LD",
								rows.get(0).getNewLine());
				assertEquals(
								"THE &#39;FOX&#39; JUMPS OVER THE <span class=\"editNewInline\">&lt;LAZY&gt; </span>&#39;DOG&#39;.",
								rows.get(1).getNewLine());
				assertEquals("", rows.get(2).getNewLine());
		}

		@Test
		public void testEqualDeltaIsReportedAsEqualWithoutInlineDiffs() {
				List<String> original = Arrays.asList("same", "before");
				List<String> revised = Arrays.asList("same", "after");
				Patch<String> patch = DiffUtils.diff(original, revised, true);

				List<DiffRow> rows =
								DiffRowGenerator.create().showInlineDiffs(false).build().generateDiffRows(original, patch);

				assertEquals(2, rows.size());
				assertEquals(DiffRow.Tag.EQUAL, rows.get(0).getTag());
				assertEquals("same", rows.get(0).getOldLine());
				assertEquals(DiffRow.Tag.CHANGE, rows.get(1).getTag());
		}

		@Test
		public void testEqualDeltaIsReportedAsEqualWithInlineDiffs() {
				List<String> original = Arrays.asList("same", "before");
				List<String> revised = Arrays.asList("same", "after");
				Patch<String> patch = DiffUtils.diff(original, revised, true);

				List<DiffRow> rows =
								DiffRowGenerator.create().showInlineDiffs(true).build().generateDiffRows(original, patch);

				assertEquals(2, rows.size());
				assertEquals(DiffRow.Tag.EQUAL, rows.get(0).getTag());
				assertEquals("same", rows.get(0).getNewLine());
				assertEquals(DiffRow.Tag.CHANGE, rows.get(1).getTag());
		}
}
