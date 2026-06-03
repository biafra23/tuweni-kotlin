// Copyright The Tuweni Authors
// SPDX-License-Identifier: Apache-2.0
@file:Suppress("DEPRECATION")

package org.apache.tuweni.concurrent

import io.vertx.core.Vertx
import io.vertx.core.WorkerExecutor
import java.util.Objects.requireNonNull
import java.util.concurrent.CompletableFuture
import java.util.concurrent.CompletionException
import java.util.concurrent.Executor
import java.util.concurrent.ForkJoinPool
import java.util.concurrent.Future
import java.util.concurrent.TimeUnit
import java.util.concurrent.TimeoutException
import java.util.function.Consumer
import java.util.function.Function
import java.util.function.Supplier
import java.util.stream.Stream

/** A completion that will be complete at a future time. */
interface AsyncCompletion {

  companion object {

    @JvmField
    val COMPLETED: AsyncCompletion =
      DefaultCompletableAsyncCompletion(CompletableFuture.completedFuture(null))

    /**
     * Return an already completed completion.
     *
     * @return A completed completion.
     */
    @JvmStatic
    fun completed(): AsyncCompletion = COMPLETED

    /**
     * Return an already failed completion, caused by the given exception.
     *
     * @param ex The exception.
     * @return A failed result.
     */
    @JvmStatic
    fun exceptional(ex: Throwable): AsyncCompletion {
      requireNonNull(ex)
      val completion: CompletableAsyncCompletion = DefaultCompletableAsyncCompletion()
      completion.completeExceptionally(ex)
      return completion
    }

    /**
     * Return an incomplete completion, that can be later completed or failed.
     *
     * @return An incomplete completion.
     */
    @JvmStatic
    fun incomplete(): CompletableAsyncCompletion = DefaultCompletableAsyncCompletion()

    /**
     * Returns an [AsyncCompletion] that completes when all of the given completions complete. If
     * any completions complete exceptionally, then the resulting completion also completes
     * exceptionally.
     */
    @JvmStatic
    fun allOf(vararg cs: AsyncCompletion): AsyncCompletion = allOf(cs.toList().stream())

    /**
     * Returns an [AsyncCompletion] that completes when all of the given completions complete. If
     * any completions complete exceptionally, then the resulting completion also completes
     * exceptionally.
     */
    @JvmStatic
    fun allOf(cs: Collection<AsyncCompletion>): AsyncCompletion = allOf(cs.stream())

    /**
     * Returns an [AsyncCompletion] that completes when all of the given completions complete. If
     * any completions complete exceptionally, then the resulting completion also completes
     * exceptionally.
     */
    @JvmStatic
    fun allOf(cs: Stream<AsyncCompletion>): AsyncCompletion {
      val completableFutures =
        cs.map { completion ->
          val javaFuture = CompletableFuture<Void>()
          completion.whenComplete { ex ->
            if (ex == null) {
              javaFuture.complete(null)
            } else {
              javaFuture.completeExceptionally(ex)
            }
          }
          javaFuture
        }
          .toArray { size -> arrayOfNulls<CompletableFuture<Void>>(size) }
      return DefaultCompletableAsyncCompletion(CompletableFuture.allOf(*completableFutures))
    }

    /**
     * Returns a completion that, after the given function executes on a vertx context and returns
     * a completion, completes when the completion from the function does.
     */
    @JvmStatic
    fun runOnContext(vertx: Vertx, fn: Supplier<out AsyncCompletion>): AsyncCompletion {
      requireNonNull(fn)
      val completion = incomplete()
      vertx.runOnContext {
        try {
          fn.get().whenComplete { ex2 ->
            if (ex2 == null) {
              try {
                completion.complete()
              } catch (ex3: Throwable) {
                completion.completeExceptionally(ex3)
              }
            } else {
              completion.completeExceptionally(ex2)
            }
          }
        } catch (ex1: Throwable) {
          completion.completeExceptionally(ex1)
        }
      }
      return completion
    }

    /**
     * Returns a completion that completes after the given action executes on a vertx context.
     *
     * Note that the given function is run directly on the context and should not block.
     */
    @JvmStatic
    fun runOnContext(vertx: Vertx, action: Runnable): AsyncCompletion {
      requireNonNull(action)
      val completion = incomplete()
      vertx.runOnContext {
        try {
          action.run()
          completion.complete()
        } catch (ex: Throwable) {
          completion.completeExceptionally(ex)
        }
      }
      return completion
    }

    /**
     * Returns a completion that completes after the given blocking action executes asynchronously
     * on [ForkJoinPool.commonPool].
     */
    @JvmStatic
    fun executeBlocking(action: Runnable): AsyncCompletion {
      requireNonNull(action)
      val completion = incomplete()
      ForkJoinPool.commonPool().execute {
        try {
          action.run()
          completion.complete()
        } catch (ex: Throwable) {
          completion.completeExceptionally(ex)
        }
      }
      return completion
    }

    /**
     * Returns a completion that completes after the given blocking action executes asynchronously
     * on an [Executor].
     */
    @JvmStatic
    fun executeBlocking(executor: Executor, action: Runnable): AsyncCompletion {
      requireNonNull(action)
      val completion = incomplete()
      executor.execute {
        try {
          action.run()
          completion.complete()
        } catch (ex: Throwable) {
          completion.completeExceptionally(ex)
        }
      }
      return completion
    }

    /**
     * Returns a completion that completes after the given blocking action executes asynchronously
     * on a vertx context.
     */
    @JvmStatic
    fun executeBlocking(vertx: Vertx, action: Runnable): AsyncCompletion {
      requireNonNull(action)
      val completion = incomplete()
      vertx.executeBlocking<Void>(
        { future ->
          action.run()
          future.complete()
        },
        false,
      ) { res ->
        if (res.succeeded()) {
          completion.complete()
        } else {
          completion.completeExceptionally(res.cause())
        }
      }
      return completion
    }

    /**
     * Returns a completion that completes after the given blocking action executes asynchronously
     * on a vertx executor.
     */
    @JvmStatic
    fun executeBlocking(executor: WorkerExecutor, action: Runnable): AsyncCompletion {
      requireNonNull(action)
      val completion = incomplete()
      executor.executeBlocking<Void>(
        { future ->
          action.run()
          future.complete()
        },
        false,
      ) { res ->
        if (res.succeeded()) {
          completion.complete()
        } else {
          completion.completeExceptionally(res.cause())
        }
      }
      return completion
    }
  }

  /** Returns `true` if completed normally, completed exceptionally or cancelled. */
  fun isDone(): Boolean

  /** Returns `true` if completed exceptionally or cancelled. */
  fun isCompletedExceptionally(): Boolean

  /**
   * Attempt to cancel execution of this task.
   *
   * @return `true` if this completion transitioned to a cancelled state.
   */
  fun cancel(): Boolean

  /** Returns `true` if this task was cancelled before it completed normally. */
  fun isCancelled(): Boolean

  /** Waits if necessary for the computation to complete. */
  @Throws(CompletionException::class, InterruptedException::class)
  fun join()

  /** Waits if necessary for at most the given time for the computation to complete. */
  @Throws(CompletionException::class, TimeoutException::class, InterruptedException::class)
  fun join(timeout: Long, unit: TimeUnit)

  /**
   * Returns a new completion that, when this completion completes normally, completes with the
   * same value or exception as the result returned after executing the given function.
   */
  fun <U> then(fn: Supplier<out AsyncResult<U>>): AsyncResult<U>

  /**
   * Returns a new result that, when this completion completes normally, completes with the same
   * value or exception as the completion returned after executing the given function on the vertx
   * context.
   */
  fun <U> thenSchedule(vertx: Vertx, fn: Supplier<out AsyncResult<U>>): AsyncResult<U>

  /**
   * Returns a new completion that, when this completion completes normally, completes after given
   * action is executed.
   */
  fun thenRun(runnable: Runnable): AsyncCompletion

  /**
   * Returns a new completion that, when this completion completes normally, completes after the
   * given action is executed on the vertx context.
   */
  fun thenScheduleRun(vertx: Vertx, runnable: Runnable): AsyncCompletion

  /**
   * Returns a new completion that, when this completion completes normally, completes after the
   * given blocking action is executed on the vertx context.
   */
  fun thenScheduleBlockingRun(vertx: Vertx, runnable: Runnable): AsyncCompletion

  /**
   * Returns a new completion that, when this completion completes normally, completes after the
   * given blocking action is executed on the vertx executor.
   */
  fun thenScheduleBlockingRun(executor: WorkerExecutor, runnable: Runnable): AsyncCompletion

  /**
   * When this result completes normally, invokes the given function with the resulting value and
   * obtain a new [AsyncCompletion].
   */
  fun thenCompose(fn: Supplier<out AsyncCompletion>): AsyncCompletion

  /**
   * Returns a completion that, when this result completes normally, completes with the value
   * obtained after executing the supplied function.
   */
  fun <U> thenSupply(supplier: Supplier<out U>): AsyncResult<U>

  /**
   * Returns a completion that, when this result completes normally, completes with the value
   * obtained after executing the supplied function on the vertx context.
   */
  fun <U> thenSupply(vertx: Vertx, supplier: Supplier<out U>): AsyncResult<U>

  /**
   * Returns a completion that, when this completion and the supplied result both complete
   * normally, completes after executing the supplied function with the value from the supplied
   * result as an argument.
   */
  fun <U> thenConsume(other: AsyncResult<out U>, consumer: Consumer<in U>): AsyncCompletion

  /**
   * Returns a result that, when this completion and the other result both complete normally,
   * completes with the value obtained from executing the supplied function with the value from the
   * other result as an argument.
   */
  fun <U, V> thenApply(other: AsyncResult<out U>, fn: Function<in U, out V>): AsyncResult<V>

  /**
   * Returns a completion that completes when both this completion and the other complete normally.
   */
  fun thenCombine(other: AsyncCompletion): AsyncCompletion

  /**
   * Returns a new completion that, when this result completes exceptionally, completes after
   * executing the supplied function. Otherwise, if this result completes normally, then the
   * returned result also completes normally with the same value.
   */
  fun exceptionally(consumer: Consumer<in Throwable>): AsyncCompletion

  /**
   * Returns a new completion that completes in the same manner as this completion, after executing
   * the given function with this completion's exception (if any).
   */
  fun whenComplete(consumer: Consumer<in Throwable?>): AsyncCompletion

  /**
   * Returns a new result that, when this result completes either normally or exceptionally,
   * completes with the value obtained from executing the supplied function with this result's
   * exception (if any) as an argument.
   */
  fun <U> handle(fn: Function<in Throwable?, out U>): AsyncResult<U>

  /**
   * Returns a new completion that completes successfully, after executing the given function with
   * this completion's exception (if any).
   */
  fun accept(consumer: Consumer<in Throwable?>): AsyncCompletion

  /**
   * Returns the underlying future associated with this instance.
   *
   * Note taking action directly on this future will impact this object.
   */
  fun toFuture(): Future<Void>
}
