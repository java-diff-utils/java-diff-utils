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
package com.github.difflib.patch;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.github.difflib.DiffUtils;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;

class PatchGetDeltasTest {

		private static Patch<String> patchWithManyDeltas(List<String> original, List<String> revised) {
				for (int i = 0; i < 400; i++) {
						original.add("line " + i);
						revised.add(i % 5 == 0 ? "changed " + i : "line " + i);
				}
				return DiffUtils.diff(original, revised);
		}

		@Test
		void getDeltasDoesNotHandOutTheInternalList() {
				Patch<String> patch = patchWithManyDeltas(new ArrayList<>(), new ArrayList<>());
				int deltaCount = patch.getDeltas().size();
				assertTrue(deltaCount > 1, "expected a patch with several deltas");

				patch.getDeltas().clear();

				assertEquals(deltaCount, patch.getDeltas().size());
		}

		@Test
		void concurrentReadersOfOnePatchGetTheSameResult() throws Exception {
				List<String> original = new ArrayList<>();
				List<String> revised = new ArrayList<>();
				Patch<String> patch = patchWithManyDeltas(original, revised);
				List<String> source = Collections.unmodifiableList(original);

				int threads = 8;
				Map<String, Integer> failures = new ConcurrentHashMap<>();
				CountDownLatch start = new CountDownLatch(1);
				CountDownLatch done = new CountDownLatch(threads);
				for (int t = 0; t < threads; t++) {
						Thread thread = new Thread(() -> {
								try {
										start.await();
										for (int i = 0; i < 500; i++) {
												if (!revised.equals(patch.applyTo(source))) {
														failures.merge("wrong result", 1, Integer::sum);
												}
										}
								} catch (Throwable ex) {
										failures.merge(ex.getClass().getName(), 1, Integer::sum);
								} finally {
										done.countDown();
								}
						});
						thread.setDaemon(true);
						thread.start();
				}
				start.countDown();
				assertTrue(done.await(60, TimeUnit.SECONDS), "readers did not finish");

				assertEquals(Collections.emptyMap(), failures);
		}
}
