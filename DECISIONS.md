# Decisions

Entries are dated, append-only ADRs.

## 2026-11-29 — Add eachBatch exhaustive keyset iterator to ParseQuery

- **Status:** Accepted
- **Context:** ParseQuery.find() is page-bounded and callers can silently truncate when iterating over more than one page. The app needs an additive, exhaustive iteration primitive in the fork (io.github.mokhtarabadi:parse).
- **Decision:** Add `EachBatchCallback<T>`, `EachBatchOptions` (batchSize only), and `ParseQuery.eachBatch`/`eachBatchInBackground`. Iteration uses keyset pagination ordered by `objectId` ascending, with continuation `where objectId > lastId`; limit/skip/order are managed by the pager and pre-existing limit/skip/explicit ordering are rejected with `IllegalArgumentException`. Iteration terminates only on an empty batch; `onBatch` returning `false` stops after the batch; callback `RuntimeException` is routed to `onError` and terminates. No network master-key query flag is exposed because this fork has no such API (`ignoreACLs` is LDS-only). `find()` emits a debug-level unset-limit warning deduped per class name.
- **Consequences:** Additive API only; existing query behavior is unchanged except the debug warning on unset-limit `find()`. Callers gain a safe exhaustive iteration path. Published as 4.4.6 through the existing Central tag workflow.
- **Rollback:** App pins 4.4.5; fork 4.4.6 remains published but unused. Remove the API in a future major if replaced.
