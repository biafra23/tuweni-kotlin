// Copyright The Tuweni Authors
// SPDX-License-Identifier: Apache-2.0
package org.apache.tuweni.concurrent

import java.util.concurrent.CompletableFuture

/**
 * An [AsyncCompletion] that can later be completed successfully or with a provided exception.
 */
interface CompletableAsyncCompletion : AsyncCompletion {

  /**
   * Complete this completion.
   *
   * @return `true` if this invocation caused this completion to transition to a completed state,
   *     else `false`.
   */
  fun complete(): Boolean

  /**
   * Complete this completion with the given exception.
   *
   * @param ex The exception to complete this result with.
   * @return `true` if this invocation caused this completion to transition to a completed state,
   *     else `false`.
   */
  fun completeExceptionally(ex: Throwable): Boolean

  /**
   * Returns the underlying completable future associated with this instance.
   *
   * Note taking action directly on this future will impact this object.
   */
  override fun toFuture(): CompletableFuture<Void>
}
