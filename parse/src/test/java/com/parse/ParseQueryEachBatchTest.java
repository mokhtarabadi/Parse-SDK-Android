/*
 * Copyright (c) 2015-present, Parse, LLC.
 * All rights reserved.
 *
 * This source code is licensed under the BSD-style license found in the
 * LICENSE file in the root directory of this source tree. An additional grant
 * of patent rights can be found in the PATENTS file in the same directory.
 */
package com.parse;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.parse.boltsinternal.Task;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.mockito.ArgumentCaptor;

/**
 * Tests for {@link ParseQuery#eachBatch}. The query controller is mocked so no network call is
 * made. This suite pins the empty-batch terminator, cursor progress, and the precondition contract.
 */
public class ParseQueryEachBatchTest {

    @Before
    public void setUp() {
        ParseTestUtils.setTestParseUser();
        ParseObject.registerSubclass(ParseUser.class);
    }

    @After
    public void tearDown() {
        ParseObject.unregisterSubclass(ParseUser.class);
        ParseCorePlugins.getInstance().reset();
        Parse.disableLocalDatastore();
    }

    private static ParseObject obj(String className, String id) {
        ParseObject o = new ParseObject(className);
        o.setObjectId(id);
        return o;
    }

    @SuppressWarnings("unchecked")
    private ParseQueryController mockFindBatches(List<List<ParseObject>> batches) {
        ParseCorePlugins.getInstance().reset();
        ParseTestUtils.setTestParseUser();
        ParseObject.registerSubclass(ParseUser.class);
        ParseQueryController controller = mock(ParseQueryController.class);
        ParseCorePlugins.getInstance().registerQueryController(controller);
        final AtomicInteger index = new AtomicInteger(0);
        when(controller.findAsync(
                        any(ParseQuery.State.class), any(ParseUser.class), any(Task.class)))
                .thenAnswer(
                        invocation -> {
                            int i = index.getAndIncrement();
                            List<ParseObject> result =
                                    i < batches.size()
                                            ? batches.get(i)
                                            : Collections.<ParseObject>emptyList();
                            return Task.forResult(result);
                        });
        return controller;
    }

    @Test
    public void testEachBatchIteratesMultiplePagesAndStopsOnEmptyBatch() {
        List<ParseObject> page1 = Arrays.asList(obj("Test", "a"), obj("Test", "b"));
        List<ParseObject> page2 = Arrays.asList(obj("Test", "c"));
        List<ParseObject> page3 = Collections.<ParseObject>emptyList();
        mockFindBatches(Arrays.asList(page1, page2, page3));

        final List<String> seen = new ArrayList<>();
        final AtomicInteger batches = new AtomicInteger(0);
        ParseQuery<ParseObject> query = ParseQuery.getQuery("Test");
        query.eachBatch(
                2,
                new EachBatchCallback<ParseObject>() {
                    @Override
                    public boolean onBatch(List<ParseObject> objects, ParseException e) {
                        batches.incrementAndGet();
                        for (ParseObject o : objects) {
                            seen.add(o.getObjectId());
                        }
                        return true;
                    }

                    @Override
                    public void onError(ParseException e) {
                        fail("unexpected error: " + e);
                    }
                });

        assertEquals(Arrays.asList("a", "b", "c"), seen);
        assertEquals(2, batches.get());
    }

    @Test
    public void testEachBatchUsesObjectIdCursorAndNoSkip() {
        List<ParseObject> page1 = Arrays.asList(obj("Test", "id1"), obj("Test", "id2"));
        List<ParseObject> page2 = Collections.<ParseObject>emptyList();
        ParseQueryController controller = mockFindBatches(Arrays.asList(page1, page2));

        ParseQuery<ParseObject> query = ParseQuery.getQuery("Test");
        query.eachBatch(
                2,
                new EachBatchCallback<ParseObject>() {
                    @Override
                    public boolean onBatch(List<ParseObject> objects, ParseException e) {
                        return true;
                    }

                    @Override
                    public void onError(ParseException e) {
                        fail("unexpected error: " + e);
                    }
                });

        ArgumentCaptor<ParseQuery.State> captor = ArgumentCaptor.forClass(ParseQuery.State.class);
        //noinspection unchecked
        org.mockito.Mockito.verify(controller, org.mockito.Mockito.times(2))
                .findAsync(captor.capture(), any(ParseUser.class), any(Task.class));
        List<ParseQuery.State> states = captor.getAllValues();
        assertEquals(2, states.get(0).limit());
        assertEquals(0, states.get(0).skip());
        assertEquals(Arrays.asList("objectId"), states.get(0).order());
        assertEquals(2, states.get(1).limit());
        assertEquals(0, states.get(1).skip());
        assertEquals(Arrays.asList("objectId"), states.get(1).order());
        ParseQuery.QueryConstraints constraints = states.get(1).constraints();
        Object idConstraint = constraints.get("objectId");
        assertNotNull(idConstraint);
        assertTrue(idConstraint instanceof ParseQuery.KeyConstraints);
        ParseQuery.KeyConstraints keyConstraints = (ParseQuery.KeyConstraints) idConstraint;
        assertEquals("id2", keyConstraints.get("$gt"));
    }

    @Test
    public void testEachBatchRejectsPreExistingLimit() {
        ParseQuery<ParseObject> query = ParseQuery.getQuery("Test");
        query.setLimit(10);
        try {
            query.eachBatch(
                    2,
                    new EachBatchCallback<ParseObject>() {
                        @Override
                        public boolean onBatch(List<ParseObject> objects, ParseException e) {
                            return true;
                        }

                        @Override
                        public void onError(ParseException e) {}
                    });
            fail("expected IllegalArgumentException");
        } catch (IllegalArgumentException expected) {
            assertTrue(expected.getMessage().contains("limit"));
        }
    }

    @Test
    public void testEachBatchRejectsPreExistingSkip() {
        ParseQuery<ParseObject> query = ParseQuery.getQuery("Test");
        query.setSkip(5);
        try {
            query.eachBatch(
                    2,
                    new EachBatchCallback<ParseObject>() {
                        @Override
                        public boolean onBatch(List<ParseObject> objects, ParseException e) {
                            return true;
                        }

                        @Override
                        public void onError(ParseException e) {}
                    });
            fail("expected IllegalArgumentException");
        } catch (IllegalArgumentException expected) {
            assertTrue(expected.getMessage().contains("skip"));
        }
    }

    @Test
    public void testEachBatchRejectsPreExistingOrdering() {
        ParseQuery<ParseObject> query = ParseQuery.getQuery("Test");
        query.orderByAscending("createdAt");
        try {
            query.eachBatch(
                    2,
                    new EachBatchCallback<ParseObject>() {
                        @Override
                        public boolean onBatch(List<ParseObject> objects, ParseException e) {
                            return true;
                        }

                        @Override
                        public void onError(ParseException e) {}
                    });
            fail("expected IllegalArgumentException");
        } catch (IllegalArgumentException expected) {
            assertTrue(expected.getMessage().contains("ordering"));
        }
    }

    @Test
    public void testEachBatchStopsWhenCallbackReturnsFalse() {
        List<ParseObject> page1 = Arrays.asList(obj("Test", "a"));
        List<ParseObject> page2 = Arrays.asList(obj("Test", "b"));
        mockFindBatches(Arrays.asList(page1, page2, Collections.<ParseObject>emptyList()));

        final AtomicInteger batches = new AtomicInteger(0);
        ParseQuery<ParseObject> query = ParseQuery.getQuery("Test");
        query.eachBatch(
                1,
                new EachBatchCallback<ParseObject>() {
                    @Override
                    public boolean onBatch(List<ParseObject> objects, ParseException e) {
                        batches.incrementAndGet();
                        return false;
                    }

                    @Override
                    public void onError(ParseException e) {
                        fail("unexpected error: " + e);
                    }
                });

        assertEquals(1, batches.get());
    }

    @Test
    public void testEachBatchCallbackThrowRoutesToOnError() {
        List<ParseObject> page1 = Arrays.asList(obj("Test", "a"));
        mockFindBatches(Arrays.asList(page1, Collections.<ParseObject>emptyList()));

        final AtomicInteger errors = new AtomicInteger(0);
        final RuntimeException boom = new RuntimeException("boom");
        ParseQuery<ParseObject> query = ParseQuery.getQuery("Test");
        query.eachBatch(
                1,
                new EachBatchCallback<ParseObject>() {
                    @Override
                    public boolean onBatch(List<ParseObject> objects, ParseException e) {
                        throw boom;
                    }

                    @Override
                    public void onError(ParseException e) {
                        errors.incrementAndGet();
                        assertNotNull(e);
                    }
                });

        assertEquals(1, errors.get());
    }

    @Test
    public void testEachBatchFailsWhenBatchHasNoObjectIdCursor() {
        ParseObject noId = new ParseObject("Test");
        mockFindBatches(Arrays.asList(Arrays.asList(noId)));

        final AtomicInteger errors = new AtomicInteger(0);
        ParseQuery<ParseObject> query = ParseQuery.getQuery("Test");
        query.eachBatch(
                1,
                new EachBatchCallback<ParseObject>() {
                    @Override
                    public boolean onBatch(List<ParseObject> objects, ParseException e) {
                        fail("should not receive batch without cursor progress");
                        return true;
                    }

                    @Override
                    public void onError(ParseException e) {
                        errors.incrementAndGet();
                    }
                });

        assertEquals(1, errors.get());
    }

    @Test
    public void testUnsetLimitWarningIsDedupedPerClass() throws Exception {
        mockFindBatches(Arrays.asList(Collections.<ParseObject>emptyList()));
        ParseQuery<ParseObject> q1 = ParseQuery.getQuery("WarnClassDedup");
        q1.findInBackground();

        mockFindBatches(Arrays.asList(Collections.<ParseObject>emptyList()));
        ParseQuery<ParseObject> q2 = ParseQuery.getQuery("WarnClassDedup");
        q2.findInBackground();

        java.lang.reflect.Field f = ParseQuery.class.getDeclaredField("unsetLimitWarnedClasses");
        f.setAccessible(true);
        @SuppressWarnings("unchecked")
        java.util.Set<String> warned = (java.util.Set<String>) f.get(null);
        assertTrue(warned.contains("WarnClassDedup"));
    }

    @Test
    public void testEachBatchDoesNotMutateSourceQuery() {
        mockFindBatches(
                Arrays.asList(
                        Arrays.asList(obj("Test", "a")), Collections.<ParseObject>emptyList()));

        ParseQuery<ParseObject> query = ParseQuery.getQuery("Test");
        query.whereEqualTo("k", "v");
        ParseQuery.State stateBefore = query.getBuilder().build();
        query.eachBatch(
                1,
                new EachBatchCallback<ParseObject>() {
                    @Override
                    public boolean onBatch(List<ParseObject> objects, ParseException e) {
                        return true;
                    }

                    @Override
                    public void onError(ParseException e) {
                        fail("unexpected error: " + e);
                    }
                });
        ParseQuery.State stateAfter = query.getBuilder().build();
        assertEquals(stateBefore.limit(), stateAfter.limit());
        assertEquals(stateBefore.skip(), stateAfter.skip());
        assertEquals(stateBefore.order(), stateAfter.order());
        assertEquals(stateBefore.constraints().get("k"), stateAfter.constraints().get("k"));
    }

    /** Minimal callback that never fails and always continues, used by the guard tests. */
    private static final class NoopEachBatchCallback implements EachBatchCallback<ParseObject> {
        @Override
        public boolean onBatch(List<ParseObject> objects, ParseException e) {
            return true;
        }

        @Override
        public void onError(ParseException e) {
            fail("unexpected error: " + e);
        }
    }

    @Test
    public void testEachBatchRejectsNullCallback() {
        ParseQuery<ParseObject> query = ParseQuery.getQuery("Test");
        try {
            query.eachBatch(new EachBatchOptions().setBatchSize(10), null);
            fail("expected IllegalArgumentException");
        } catch (IllegalArgumentException expected) {
            assertTrue(expected.getMessage().contains("callback"));
        }
    }

    @Test
    public void testEachBatchRejectsNullOptions() {
        ParseQuery<ParseObject> query = ParseQuery.getQuery("Test");
        try {
            query.eachBatch((EachBatchOptions) null, new NoopEachBatchCallback());
            fail("expected IllegalArgumentException");
        } catch (IllegalArgumentException expected) {
            assertTrue(expected.getMessage().contains("options"));
        }
    }

    @Test
    public void testEachBatchRejectsNonPositiveBatchSize() {
        ParseQuery<ParseObject> query = ParseQuery.getQuery("Test");
        for (int bad : new int[] {0, -1}) {
            try {
                query.eachBatch(bad, new NoopEachBatchCallback());
                fail("expected IllegalArgumentException for batchSize=" + bad);
            } catch (IllegalArgumentException expected) {
                assertTrue(expected.getMessage().contains("batchSize"));
            }
        }
    }

    @Test
    public void testEachBatchRejectsPreExistingObjectIdConstraint() {
        ParseQuery<ParseObject> query = ParseQuery.getQuery("Test");
        query.whereEqualTo("objectId", "abc");
        try {
            query.eachBatch(10, new NoopEachBatchCallback());
            fail("expected IllegalArgumentException");
        } catch (IllegalArgumentException expected) {
            assertTrue(expected.getMessage().contains("objectId"));
        }
    }

    @Test
    public void testEachBatchInBackgroundRejectsNullCallbackSynchronously() {
        ParseQuery<ParseObject> query = ParseQuery.getQuery("Test");
        try {
            query.eachBatchInBackground(10, (EachBatchCallback<ParseObject>) null);
            fail("expected IllegalArgumentException");
        } catch (IllegalArgumentException expected) {
            assertTrue(expected.getMessage().contains("callback"));
        }
    }

    @Test
    public void testEachBatchInBackgroundRejectsPreExistingLimitSynchronously() {
        ParseQuery<ParseObject> query = ParseQuery.getQuery("Test");
        query.setLimit(5);
        try {
            query.eachBatchInBackground(10, new NoopEachBatchCallback());
            fail("expected IllegalArgumentException");
        } catch (IllegalArgumentException expected) {
            assertTrue(expected.getMessage().contains("limit"));
        }
    }

    @Test(timeout = 5000)
    public void testEachBatchAbortsWhenCursorDoesNotAdvance() {
        List<ParseObject> stalled = Arrays.asList(obj("Test", "a"));
        mockFindBatches(Arrays.asList(stalled, stalled, stalled, stalled));

        final AtomicInteger errors = new AtomicInteger(0);
        ParseQuery<ParseObject> query = ParseQuery.getQuery("Test");
        query.eachBatch(
                1,
                new EachBatchCallback<ParseObject>() {
                    @Override
                    public boolean onBatch(List<ParseObject> objects, ParseException e) {
                        return true;
                    }

                    @Override
                    public void onError(ParseException e) {
                        errors.incrementAndGet();
                    }
                });

        assertEquals(1, errors.get());
    }

    @Test
    public void testEachBatchInBackgroundResolvesAfterIteration() throws Exception {
        mockFindBatches(
                Arrays.asList(
                        Arrays.asList(obj("Test", "a")), Collections.<ParseObject>emptyList()));

        final List<String> seen = Collections.synchronizedList(new ArrayList<String>());
        final AtomicReference<ParseException> error = new AtomicReference<>();
        ParseQuery<ParseObject> query = ParseQuery.getQuery("Test");
        Task<Void> task =
                query.eachBatchInBackground(
                        1,
                        new EachBatchCallback<ParseObject>() {
                            @Override
                            public boolean onBatch(List<ParseObject> objects, ParseException e) {
                                for (ParseObject o : objects) {
                                    seen.add(o.getObjectId());
                                }
                                return true;
                            }

                            @Override
                            public void onError(ParseException e) {
                                error.set(e);
                            }
                        });

        ParseTaskUtils.wait(task);
        assertNull(error.get());
        assertEquals(Arrays.asList("a"), seen);
    }

    @Test
    public void testEachBatchInBackgroundFaultsTaskAndCallsOnErrorOnce() throws Exception {
        ParseCorePlugins.getInstance().reset();
        ParseTestUtils.setTestParseUser();
        ParseObject.registerSubclass(ParseUser.class);
        ParseQueryController controller = mock(ParseQueryController.class);
        ParseCorePlugins.getInstance().registerQueryController(controller);
        final ParseException boom = new ParseException(ParseException.OTHER_CAUSE, "boom");
        when(controller.findAsync(
                        any(ParseQuery.State.class), any(ParseUser.class), any(Task.class)))
                .thenReturn(Task.<List<ParseObject>>forError(boom));

        final AtomicInteger errors = new AtomicInteger(0);
        final AtomicReference<ParseException> delivered = new AtomicReference<>();
        ParseQuery<ParseObject> query = ParseQuery.getQuery("Test");
        Task<Void> task =
                query.eachBatchInBackground(
                        10,
                        new EachBatchCallback<ParseObject>() {
                            @Override
                            public boolean onBatch(List<ParseObject> objects, ParseException e) {
                                return true;
                            }

                            @Override
                            public void onError(ParseException e) {
                                errors.incrementAndGet();
                                delivered.set(e);
                            }
                        });

        try {
            ParseTaskUtils.wait(task);
            fail("expected ParseException");
        } catch (ParseException expected) {
            assertSame(boom, expected);
        }
        assertEquals(1, errors.get());
        assertSame(boom, delivered.get());
    }

    @Test
    public void testEachBatchInBackgroundDoesNotRedeliverThrowingOnError() throws Exception {
        ParseCorePlugins.getInstance().reset();
        ParseTestUtils.setTestParseUser();
        ParseObject.registerSubclass(ParseUser.class);
        ParseQueryController controller = mock(ParseQueryController.class);
        ParseCorePlugins.getInstance().registerQueryController(controller);
        final ParseException boom = new ParseException(ParseException.OTHER_CAUSE, "boom");
        when(controller.findAsync(
                        any(ParseQuery.State.class), any(ParseUser.class), any(Task.class)))
                .thenReturn(Task.<List<ParseObject>>forError(boom));

        final AtomicInteger errors = new AtomicInteger(0);
        ParseQuery<ParseObject> query = ParseQuery.getQuery("Test");
        Task<Void> task =
                query.eachBatchInBackground(
                        10,
                        new EachBatchCallback<ParseObject>() {
                            @Override
                            public boolean onBatch(List<ParseObject> objects, ParseException e) {
                                return true;
                            }

                            @Override
                            public void onError(ParseException e) {
                                errors.incrementAndGet();
                                throw new RuntimeException("onError blew up");
                            }
                        });

        try {
            ParseTaskUtils.wait(task);
            fail("expected ParseException");
        } catch (ParseException expected) {
            assertSame(boom, expected);
        }
        assertEquals(1, errors.get());
    }

    @Test
    public void testEachBatchDoesNotMutateCallerKeyConstraints() {
        mockFindBatches(
                Arrays.asList(
                        Arrays.asList(obj("Test", "b")), Collections.<ParseObject>emptyList()));

        ParseQuery<ParseObject> query = ParseQuery.getQuery("Test");
        query.whereGreaterThan("score", 10);
        ParseQuery.KeyConstraints before =
                (ParseQuery.KeyConstraints) query.getBuilder().build().constraints().get("score");
        assertNotNull(before);

        query.eachBatch(1, new NoopEachBatchCallback());

        ParseQuery.KeyConstraints after =
                (ParseQuery.KeyConstraints) query.getBuilder().build().constraints().get("score");
        assertNotNull(after);
        // The pager must not write the keyset cursor into a caller-owned KeyConstraints instance.
        // State.Builder copies where by putAll, so the value is shared with the source query.
        assertEquals(1, after.size());
        assertEquals(10, after.get("$gt"));
    }
}
