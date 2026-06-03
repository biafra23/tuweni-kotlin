// Copyright The Tuweni Authors
// SPDX-License-Identifier: Apache-2.0
@file:Suppress("DEPRECATION")

package org.apache.tuweni.concurrent

import io.vertx.core.Vertx
import io.vertx.core.WorkerExecutor
import java.util.Collections
import java.util.Objects.requireNonNull
import java.util.concurrent.CompletableFuture
import java.util.concurrent.CompletionException
import java.util.concurrent.Executor
import java.util.concurrent.ForkJoinPool
import java.util.concurrent.TimeUnit
import java.util.concurrent.TimeoutException
import java.util.function.BiConsumer
import java.util.function.BiFunction
import java.util.function.Consumer
import java.util.function.Function
import java.util.function.Supplier
import java.util.stream.Stream

/**
 * A result that will be available at a future time.
 *
 * @param T The type of the result object.
 */
interface AsyncResult<T> {

  companion object {

    /** Return an already completed result containing the given value. */
    @JvmStatic
    fun <T> completed(value: T?): AsyncResult<T> {
      val result: CompletableAsyncResult<T> = DefaultCompletableAsyncResult()
      result.complete(value)
      return result
    }

    /** Return an already failed result, caused by the given exception. */
    @JvmStatic
    fun <T> exceptional(ex: Throwable): AsyncResult<T> {
      requireNonNull(ex)
      val result: CompletableAsyncResult<T> = DefaultCompletableAsyncResult()
      result.completeExceptionally(ex)
      return result
    }

    /** Return an incomplete result, that can be later completed or failed. */
    @JvmStatic
    fun <T> incomplete(): CompletableAsyncResult<T> = DefaultCompletableAsyncResult()

    /**
     * Returns an [AsyncCompletion] that completes when all of the given results complete. If any
     * results complete exceptionally, then the resulting completion also completes exceptionally.
     */
    @JvmStatic
    fun allOf(vararg rs: AsyncResult<*>): AsyncCompletion = allOf(rs.toList().stream())

    /**
     * Returns an [AsyncCompletion] that completes when all of the given results complete. If any
     * results complete exceptionally, then the resulting completion also completes exceptionally.
     */
    @JvmStatic
    fun allOf(rs: Collection<AsyncResult<*>>): AsyncCompletion = allOf(rs.stream())

    /**
     * Returns an [AsyncCompletion] that completes when all of the given results complete. If any
     * results complete exceptionally, then the resulting completion also completes exceptionally.
     */
    @JvmStatic
    fun allOf(rs: Stream<out AsyncResult<*>>): AsyncCompletion {
      val completableFutures =
        rs.map { result ->
          val javaFuture = CompletableFuture<Void>()
          result.whenComplete { _, ex ->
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
     * Returns a result that completes when all of the given results complete. If any results
     * complete exceptionally, then the resulting completion also completes exceptionally.
     */
    @JvmStatic
    fun <T> combine(rs: Collection<AsyncResult<out T>>): AsyncResult<List<T>> = combine(rs.stream())

    /**
     * Returns a result that completes when all of the given results complete. If any results
     * complete exceptionally, then the resulting completion also completes exceptionally.
     */
    @JvmStatic
    fun <T> combine(rs: Stream<out AsyncResult<out T>>): AsyncResult<List<T>> {
      val ls: Stream<AsyncResult<List<T>>> =
        rs.map { r -> r.thenApply<List<T>> { Collections.singletonList(it) } }
      return ls.reduce(
        completed<List<T>>(ArrayList()),
        { r1, r2 ->
          r1.thenCombine(r2) { l1, l2 ->
            val merged = ArrayList(l1)
            merged.addAll(l2)
            merged
          }
        },
      )
    }

    /**
     * Returns a result that, after the given function executes on a vertx context and returns a
     * result, completes when the returned result completes, with the same value or exception.
     *
     * Note that the given function is run directly on the context and should not block.
     */
    @JvmStatic
    fun <T> runOnContext(vertx: Vertx, fn: Supplier<out AsyncResult<T>>): AsyncResult<T> {
      requireNonNull(fn)
      val asyncResult = incomplete<T>()
      vertx.runOnContext {
        try {
          fn.get().whenComplete { u, ex2 ->
            if (ex2 == null) {
              try {
                asyncResult.complete(u)
              } catch (ex3: Throwable) {
                asyncResult.completeExceptionally(ex3)
              }
            } else {
              asyncResult.completeExceptionally(ex2)
            }
          }
        } catch (ex1: Throwable) {
          asyncResult.completeExceptionally(ex1)
        }
      }
      return asyncResult
    }

    /**
     * Returns a result that, after the given blocking function executes asynchronously on
     * [ForkJoinPool.commonPool] and returns a result, completes when the returned result
     * completes, with the same value or exception.
     */
    @JvmStatic
    fun <T> executeBlocking(fn: Supplier<T>): AsyncResult<T> {
      requireNonNull(fn)
      val asyncResult = incomplete<T>()
      ForkJoinPool.commonPool().execute {
        try {
          asyncResult.complete(fn.get())
        } catch (ex: Throwable) {
          asyncResult.completeExceptionally(ex)
        }
      }
      return asyncResult
    }

    /**
     * Returns a result that, after the given blocking function executes asynchronously on an
     * [Executor] and returns a result, completes when the returned result completes, with the same
     * value or exception.
     */
    @JvmStatic
    fun <T> executeBlocking(executor: Executor, fn: Supplier<T>): AsyncResult<T> {
      requireNonNull(fn)
      val asyncResult = incomplete<T>()
      executor.execute {
        try {
          asyncResult.complete(fn.get())
        } catch (ex: Throwable) {
          asyncResult.completeExceptionally(ex)
        }
      }
      return asyncResult
    }

    /**
     * Returns a result that, after the given blocking function executes asynchronously on a vertx
     * context and returns a result, completes when the returned result completes, with the same
     * value or exception.
     */
    @JvmStatic
    fun <T> executeBlocking(vertx: Vertx, fn: Supplier<T>): AsyncResult<T> {
      requireNonNull(fn)
      val asyncResult = incomplete<T>()
      vertx.executeBlocking<T>(
        { future -> future.complete(fn.get()) },
        false,
      ) { res ->
        if (res.succeeded()) {
          asyncResult.complete(res.result())
        } else {
          asyncResult.completeExceptionally(res.cause())
        }
      }
      return asyncResult
    }

    /**
     * Returns a result that, after the given blocking function executes asynchronously on a vertx
     * executor and returns a result, completes when the returned result completes, with the same
     * value or exception.
     */
    @JvmStatic
    fun <T> executeBlocking(executor: WorkerExecutor, fn: Supplier<T>): AsyncResult<T> {
      requireNonNull(fn)
      val asyncResult = incomplete<T>()
      executor.executeBlocking<T>(
        { future -> future.complete(fn.get()) },
        false,
      ) { res ->
        if (res.succeeded()) {
          asyncResult.complete(res.result())
        } else {
          asyncResult.completeExceptionally(res.cause())
        }
      }
      return asyncResult
    }
  }

  /** Returns `true` if completed normally, completed exceptionally or cancelled. */
  fun isDone(): Boolean

  /** Returns `true` if completed exceptionally or cancelled. */
  fun isCompletedExceptionally(): Boolean

  /**
   * Attempt to cancel execution of this task.
   *
   * @return `true` if this result transitioned to a cancelled state.
   */
  fun cancel(): Boolean

  /** Returns `true` if this task was cancelled before it completed normally. */
  fun isCancelled(): Boolean

  /** Waits if necessary for the computation to complete, and then retrieves its result. */
  @Throws(CompletionException::class, InterruptedException::class)
  fun get(): T?

  /**
   * Waits if necessary for at most the given time for the computation to complete, and then
   * retrieves its result.
   */
  @Throws(CompletionException::class, TimeoutException::class, InterruptedException::class)
  fun get(timeout: Long, unit: TimeUnit): T?

  /**
   * Returns a new result that, when this result completes normally, completes with the same value
   * or exception as the result returned after executing the given function with this results value
   * as an argument.
   */
  fun <U> then(fn: Function<in T, out AsyncResult<U>>): AsyncResult<U>

  /**
   * Returns a new result that, when this result completes normally, completes with the same value
   * or exception as the completion returned after executing the given function on the vertx
   * context with this results value as an argument.
   */
  fun <U> thenSchedule(vertx: Vertx, fn: Function<in T, out AsyncResult<U>>): AsyncResult<U>

  /**
   * When this result completes normally, invokes the given function with the resulting value and
   * obtains a new [AsyncCompletion].
   */
  fun thenCompose(fn: Function<in T, out AsyncCompletion>): AsyncCompletion

  /**
   * Returns a new completion that, when this result completes normally, completes after given
   * action is executed.
   */
  fun thenRun(runnable: Runnable): AsyncCompletion

  /**
   * Returns a new completion that, when this result completes normally, completes after the given
   * action is executed on the vertx context.
   */
  fun thenScheduleRun(vertx: Vertx, runnable: Runnable): AsyncCompletion

  /**
   * Returns a new completion that, when this result completes normally, completes after the given
   * blocking action is executed on the vertx context.
   */
  fun thenScheduleBlockingRun(vertx: Vertx, runnable: Runnable): AsyncCompletion

  /**
   * Returns a new completion that, when this result completes normally, completes after the given
   * blocking action is executed on the vertx executor.
   */
  fun thenScheduleBlockingRun(executor: WorkerExecutor, runnable: Runnable): AsyncCompletion

  /**
   * Returns a result that, when this result completes normally, completes with the value obtained
   * from executing the supplied function with this result's value as an argument.
   */
  fun <U> thenApply(fn: Function<in T, out U>): AsyncResult<U>

  /**
   * Returns a result that, when this result completes normally, completes with the value obtained
   * from executing the supplied function on the vertx context with this result's value as an
   * argument.
   */
  fun <U> thenScheduleApply(vertx: Vertx, fn: Function<in T, out U>): AsyncResult<U>

  /**
   * Returns a result that, when this result completes normally, completes with the value obtained
   * from executing the supplied blocking function on the vertx context with this result's value as
   * an argument.
   */
  fun <U> thenScheduleBlockingApply(vertx: Vertx, fn: Function<in T, out U>): AsyncResult<U>

  /**
   * Returns a result that, when this result completes normally, completes with the value obtained
   * from executing the supplied blocking function on the vertx executor with this result's value
   * as an argument.
   */
  fun <U> thenScheduleBlockingApply(
    executor: WorkerExecutor,
    fn: Function<in T, out U>,
  ): AsyncResult<U>

  /**
   * Returns a completion that, when this result completes normally, completes after executing the
   * supplied consumer with this result's value as an argument.
   */
  fun thenAccept(consumer: Consumer<in T>): AsyncCompletion

  /**
   * Returns a completion that, when this result and the other result both complete normally,
   * completes after executing the supplied consumer with both this result's value and the value
   * from the other result as arguments.
   */
  fun <U> thenAcceptBoth(
    other: AsyncResult<out U>,
    consumer: BiConsumer<in T, in U>,
  ): AsyncCompletion

  /**
   * Returns a result that, when this result and the other result both complete normally, completes
   * with the value obtained from executing the supplied function with both this result's value and
   * the value from the other result as arguments.
   */
  fun <U, V> thenCombine(
    other: AsyncResult<out U>,
    fn: BiFunction<in T, in U, out V>,
  ): AsyncResult<V>

  /**
   * Returns a new result that, when this result completes exceptionally, completes with the value
   * obtained from executing the supplied function with this result's exception as an argument.
   */
  fun exceptionally(fn: Function<Throwable, out T>): AsyncResult<T>

  /**
   * Returns a new result that completes with the same value or exception as this result, after
   * executing the given action with this result's value or exception.
   */
  fun whenComplete(action: BiConsumer<in T?, in Throwable?>): AsyncResult<T>

  /**
   * Returns a new result that, when this result completes either normally or exceptionally,
   * completes with the value obtained from executing the supplied function with this result's
   * value and exception as arguments.
   */
  fun <U> handle(fn: BiFunction<in T?, Throwable?, out U>): AsyncResult<U>

  /**
   * Returns a new completion that, when this result completes either normally or exceptionally,
   * completes after executing the supplied function with this result's value and exception as
   * arguments.
   */
  fun accept(consumer: BiConsumer<in T?, Throwable?>): AsyncCompletion
}
