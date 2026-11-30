/*
 * Copyright (c) 2015-present, Parse, LLC.
 * All rights reserved.
 *
 * This source code is licensed under the BSD-style license found in the
 * LICENSE file in the root directory of this source tree. An additional grant
 * of patent rights can be found in the PATENTS file in the same directory.
 */
package com.parse;

import java.util.List;

/**
 * A {@code EachBatchCallback} is used to run code after a {@link ParseQuery#eachBatch} batch has
 * completed.
 *
 * <p>The easiest way to use a {@code EachBatchCallback} is through an anonymous inner class.
 *
 * @see ParseQuery#eachBatch(int, EachBatchCallback)
 */
public interface EachBatchCallback<T extends ParseObject> {

    /**
     * Override this function with the code you want to run after the batch is complete.
     *
     * <p>If this callback throws a {@link RuntimeException}, the exception is routed to {@link
     * #onError(ParseException)} and the iteration terminates.
     *
     * @param objects The objects returned by this batch. Never {@code null} and never empty;
     *     iteration ends before an empty batch reaches this callback.
     * @param e Reserved. The current implementation always passes {@code null}; every iteration
     *     failure is delivered to {@link #onError(ParseException)} instead.
     * @return {@code true} to continue iterating, {@code false} to stop after this batch.
     */
    boolean onBatch(List<T> objects, ParseException e);

    /**
     * Override this function with the code you want to run when iteration fails.
     *
     * @param e The exception raised by iteration.
     */
    void onError(ParseException e);
}
