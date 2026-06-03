// Copyright The Tuweni Authors
// SPDX-License-Identifier: Apache-2.0
@file:Suppress("DEPRECATION")

package org.apache.tuweni.concurrent

import io.vertx.core.Vertx
import io.vertx.core.WorkerExecutor
import java.util.Objects.requireNonNull
import java.util.concurrent.CompletableFuture
import java.util.concurrent.CompletionException
import java.util.concurrent.ExecutionException
import java.util.concurrent.TimeUnit
import java.util.concurrent.TimeoutException
import java.util.function.BiConsumer
import java.util.function.BiFunction
import java.util.function.Consumer
import java.util.function.Function

internal class DefaultCompletableAsyncResult<T>(
  private val future: CompletableFuture<T>,
) : CompletableAsyncResult<T> {

  constructor() : this(CompletableFuture<T>())

  override fun complete(value: T?): Boolean = future.complete(value)

  override fun completeExceptionally(ex: Throwable): Boolean = future.completeExceptionally(ex)

  override fun cancel(): Boolean = future.cancel(false)

  override fun isDone(): Boolean = future.isDone

  override fun isCompletedExceptionally(): Boolean = future.isCompletedExceptionally

  override fun isCancelled(): Boolean = future.isCancelled

  override fun get(): T? {
    return try {
      get(10, TimeUnit.SECONDS)
    } catch (ex: TimeoutException) {
      throw RuntimeException(
        "Default timeout triggered for blocking call to AsyncResult::get()",
        ex,
      )
    }
  }

  override fun get(timeout: Long, unit: TimeUnit): T? {
    requireNonNull(unit)
    return try {
      future.get(timeout, unit)
    } catch (ex: ExecutionException) {
      throw CompletionException(ex.message, ex.cause)
    }
  }

  override fun <U> then(fn: Function<in T, out AsyncResult<U>>): AsyncResult<U> {
    requireNonNull(fn)
    val asyncResult = AsyncResult.incomplete<U>()
    future.whenComplete { t, ex1 ->
      if (ex1 == null) {
        try {
          fn.apply(t).whenComplete { u, ex3 ->
            if (ex3 == null) {
              asyncResult.complete(u)
            } else {
              asyncResult.completeExceptionally(ex3)
            }
          }
        } catch (ex2: Throwable) {
          asyncResult.completeExceptionally(ex2)
        }
      } else {
        asyncResult.completeExceptionally(ex1)
      }
    }
    return asyncResult
  }

  override fun <U> thenSchedule(
    vertx: Vertx,
    fn: Function<in T, out AsyncResult<U>>,
  ): AsyncResult<U> {
    requireNonNull(vertx)
    requireNonNull(fn)
    val asyncResult = AsyncResult.incomplete<U>()
    future.whenComplete { t, ex1 ->
      if (ex1 == null) {
        try {
          vertx.runOnContext {
            try {
              fn.apply(t).whenComplete { u, ex4 ->
                if (ex4 == null) {
                  asyncResult.complete(u)
                } else {
                  asyncResult.completeExceptionally(ex4)
                }
              }
            } catch (ex3: Throwable) {
              asyncResult.completeExceptionally(ex3)
            }
          }
        } catch (ex2: Throwable) {
          asyncResult.completeExceptionally(ex2)
        }
      } else {
        asyncResult.completeExceptionally(ex1)
      }
    }
    return asyncResult
  }

  override fun thenCompose(fn: Function<in T, out AsyncCompletion>): AsyncCompletion {
    requireNonNull(fn)
    val completion = AsyncCompletion.incomplete()
    future.whenComplete { t, ex1 ->
      if (ex1 == null) {
        try {
          fn.apply(t).whenComplete { ex3 ->
            if (ex3 == null) {
              completion.complete()
            } else {
              completion.completeExceptionally(ex3)
            }
          }
        } catch (ex2: Throwable) {
          completion.completeExceptionally(ex2)
        }
      } else {
        completion.completeExceptionally(ex1)
      }
    }
    return completion
  }

  override fun thenRun(runnable: Runnable): AsyncCompletion {
    requireNonNull(runnable)
    return DefaultCompletableAsyncCompletion(future.thenRun(runnable))
  }

  override fun thenScheduleRun(vertx: Vertx, runnable: Runnable): AsyncCompletion {
    requireNonNull(vertx)
    requireNonNull(runnable)
    val completion = AsyncCompletion.incomplete()
    future.whenComplete { _, ex1 ->
      if (ex1 == null) {
        try {
          vertx.runOnContext {
            try {
              runnable.run()
            } catch (ex3: Throwable) {
              completion.completeExceptionally(ex3)
              return@runOnContext
            }
            completion.complete()
          }
        } catch (ex2: Throwable) {
          completion.completeExceptionally(ex2)
        }
      } else {
        completion.completeExceptionally(ex1)
      }
    }
    return completion
  }

  override fun thenScheduleBlockingRun(vertx: Vertx, runnable: Runnable): AsyncCompletion {
    requireNonNull(vertx)
    requireNonNull(runnable)
    val completion = AsyncCompletion.incomplete()
    future.whenComplete { _, ex1 ->
      if (ex1 == null) {
        try {
          vertx.executeBlocking<Void>(
            { vertxFuture ->
              runnable.run()
              vertxFuture.complete(null)
            },
            false,
          ) { res ->
            if (res.succeeded()) {
              completion.complete()
            } else {
              completion.completeExceptionally(res.cause())
            }
          }
        } catch (ex2: Throwable) {
          completion.completeExceptionally(ex2)
        }
      } else {
        completion.completeExceptionally(ex1)
      }
    }
    return completion
  }

  override fun thenScheduleBlockingRun(
    executor: WorkerExecutor,
    runnable: Runnable,
  ): AsyncCompletion {
    requireNonNull(executor)
    requireNonNull(runnable)
    val completion = AsyncCompletion.incomplete()
    future.whenComplete { _, ex1 ->
      if (ex1 == null) {
        try {
          executor.executeBlocking<Void>(
            { vertxFuture ->
              runnable.run()
              vertxFuture.complete(null)
            },
            false,
          ) { res ->
            if (res.succeeded()) {
              completion.complete()
            } else {
              completion.completeExceptionally(res.cause())
            }
          }
        } catch (ex2: Throwable) {
          completion.completeExceptionally(ex2)
        }
      } else {
        completion.completeExceptionally(ex1)
      }
    }
    return completion
  }

  override fun <U> thenApply(fn: Function<in T, out U>): AsyncResult<U> {
    requireNonNull(fn)
    return DefaultCompletableAsyncResult(future.thenApply(fn))
  }

  override fun <U> thenScheduleApply(
    vertx: Vertx,
    fn: Function<in T, out U>,
  ): AsyncResult<U> {
    requireNonNull(vertx)
    requireNonNull(fn)
    val asyncResult = AsyncResult.incomplete<U>()
    future.whenComplete { t, ex1 ->
      if (ex1 == null) {
        try {
          vertx.runOnContext {
            try {
              asyncResult.complete(fn.apply(t))
            } catch (ex3: Throwable) {
              asyncResult.completeExceptionally(ex3)
            }
          }
        } catch (ex2: Throwable) {
          asyncResult.completeExceptionally(ex2)
        }
      } else {
        asyncResult.completeExceptionally(ex1)
      }
    }
    return asyncResult
  }

  override fun <U> thenScheduleBlockingApply(
    vertx: Vertx,
    fn: Function<in T, out U>,
  ): AsyncResult<U> {
    requireNonNull(vertx)
    requireNonNull(fn)
    val asyncResult = AsyncResult.incomplete<U>()
    future.whenComplete { t, ex1 ->
      if (ex1 == null) {
        try {
          vertx.executeBlocking<U>(
            { vertxFuture -> vertxFuture.complete(fn.apply(t)) },
            false,
          ) { res ->
            if (res.succeeded()) {
              asyncResult.complete(res.result())
            } else {
              asyncResult.completeExceptionally(res.cause())
            }
          }
        } catch (ex2: Throwable) {
          asyncResult.completeExceptionally(ex2)
        }
      } else {
        asyncResult.completeExceptionally(ex1)
      }
    }
    return asyncResult
  }

  override fun <U> thenScheduleBlockingApply(
    executor: WorkerExecutor,
    fn: Function<in T, out U>,
  ): AsyncResult<U> {
    requireNonNull(executor)
    requireNonNull(fn)
    val asyncResult = AsyncResult.incomplete<U>()
    future.whenComplete { t, ex1 ->
      if (ex1 == null) {
        try {
          executor.executeBlocking<U>(
            { vertxFuture -> vertxFuture.complete(fn.apply(t)) },
            false,
          ) { res ->
            if (res.succeeded()) {
              asyncResult.complete(res.result())
            } else {
              asyncResult.completeExceptionally(res.cause())
            }
          }
        } catch (ex2: Throwable) {
          asyncResult.completeExceptionally(ex2)
        }
      } else {
        asyncResult.completeExceptionally(ex1)
      }
    }
    return asyncResult
  }

  override fun thenAccept(consumer: Consumer<in T>): AsyncCompletion {
    requireNonNull(consumer)
    return DefaultCompletableAsyncCompletion(future.thenAccept(consumer))
  }

  override fun <U> thenAcceptBoth(
    other: AsyncResult<out U>,
    consumer: BiConsumer<in T, in U>,
  ): AsyncCompletion {
    requireNonNull(other)
    requireNonNull(consumer)
    return DefaultCompletableAsyncCompletion(
      future.thenAccept { t -> other.thenAccept { u -> consumer.accept(t, u) } },
    )
  }

  override fun <U, V> thenCombine(
    other: AsyncResult<out U>,
    fn: BiFunction<in T, in U, out V>,
  ): AsyncResult<V> {
    requireNonNull(other)
    requireNonNull(fn)
    val asyncResult = AsyncResult.incomplete<V>()
    future.whenComplete { t, ex1 ->
      if (ex1 == null) {
        try {
          other.whenComplete { u, ex3 ->
            if (ex3 == null) {
              @Suppress("UNCHECKED_CAST")
              asyncResult.complete(fn.apply(t, u as U))
            } else {
              asyncResult.completeExceptionally(ex3)
            }
          }
        } catch (ex2: Throwable) {
          asyncResult.completeExceptionally(ex2)
        }
      } else {
        asyncResult.completeExceptionally(ex1)
      }
    }
    return asyncResult
  }

  override fun exceptionally(fn: Function<Throwable, out T>): AsyncResult<T> {
    requireNonNull(fn)
    return DefaultCompletableAsyncResult(future.exceptionally(fn))
  }

  override fun whenComplete(action: BiConsumer<in T?, in Throwable?>): AsyncResult<T> {
    requireNonNull(action)
    return DefaultCompletableAsyncResult(future.whenComplete(action))
  }

  override fun <U> handle(fn: BiFunction<in T?, Throwable?, out U>): AsyncResult<U> {
    requireNonNull(fn)
    return DefaultCompletableAsyncResult(future.handle(fn))
  }

  override fun accept(consumer: BiConsumer<in T?, Throwable?>): AsyncCompletion {
    requireNonNull(consumer)
    return DefaultCompletableAsyncCompletion(
      future.handle { t, ex ->
        consumer.accept(t, ex)
        null
      },
    )
  }
}
