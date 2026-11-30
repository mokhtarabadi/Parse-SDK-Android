/*
 * Copyright (c) 2015-present, Parse, LLC.
 * All rights reserved.
 *
 * This source code is licensed under the BSD-style license found in the
 * LICENSE file in the root directory of this source tree. An additional grant
 * of patent rights can be found in the PATENTS file in the same directory.
 */
package com.parse;

/** Options for {@link ParseQuery#eachBatch(EachBatchOptions, EachBatchCallback)}. */
public class EachBatchOptions {

    /** The maximum number of results returned by each batch. Defaults to {@code 100}. */
    private int batchSize = 100;

    /** Returns the configured batch size. */
    public int getBatchSize() {
        return batchSize;
    }

    /**
     * Sets the maximum number of results returned by each batch.
     *
     * @param batchSize The batch size.
     * @return this, so you can chain this call.
     */
    public EachBatchOptions setBatchSize(int batchSize) {
        this.batchSize = batchSize;
        return this;
    }
}
