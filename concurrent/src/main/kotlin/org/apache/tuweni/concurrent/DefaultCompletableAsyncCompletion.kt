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
import java.util.function.Consumer
import java.util.function.Function
import java.util.function.Supplier

internal class DefaultCompletableAsyncCompletion(
  private val future: CompletableFuture<Void>,
) : CompletableAsyncCompletion {

  constructor() : this(CompletableFuture<Void>())

  override fun complete(): Boolean = future.complete(null)

  override fun completeExceptionally(ex: Throwable): Boolean = future.completeExceptionally(ex)

  override fun cancel(): Boolean = future.cancel(false)

  override fun isDone(): Boolean = future.isDone

  override fun isCompletedExceptionally(): Boolean = future.isCompletedExceptionally

  override fun isCancelled(): Boolean = future.isCancelled

  override fun join() {
    try {
      join(10, TimeUnit.SECONDS)
    } catch (ex: TimeoutException) {
      throw RuntimeException(
        "Default timeout triggered for blocking call to AsyncCompletion::join()",
        ex,
      )
    }
  }

  override fun join(timeout: Long, unit: TimeUnit) {
    requireNonNull(unit)
    try {
      future.get(timeout, unit)
    } catch (ex: ExecutionException) {
      throw CompletionException(ex.message, ex.cause)
    }
  }

  override fun <U> then(fn: Supplier<out AsyncResult<U>>): AsyncResult<U> {
    requireNonNull(fn)
    val asyncResult = AsyncResult.incomplete<U>()
    future.whenComplete { _, ex1 ->
      if (ex1 == null) {
        try {
          fn.get().whenComplete { u, ex3 ->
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
    fn: Supplier<out AsyncResult<U>>,
  ): AsyncResult<U> {
    requireNonNull(vertx)
    requireNonNull(fn)
    val asyncResult = AsyncResult.incomplete<U>()
    future.whenComplete { _, ex1 ->
      if (ex1 == null) {
        try {
          vertx.runOnContext {
            try {
              fn.get().whenComplete { u, ex4 ->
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

  override fun thenCompose(fn: Supplier<out AsyncCompletion>): AsyncCompletion {
    requireNonNull(fn)
    val completion = AsyncCompletion.incomplete()
    future.whenComplete { _, ex1 ->
      if (ex1 == null) {
        try {
          fn.get().whenComplete { ex3 ->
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

  override fun <U> thenSupply(supplier: Supplier<out U>): AsyncResult<U> {
    requireNonNull(supplier)
    return DefaultCompletableAsyncResult(future.thenApply { supplier.get() })
  }

  override fun <U> thenSupply(vertx: Vertx, supplier: Supplier<out U>): AsyncResult<U> {
    requireNonNull(vertx)
    requireNonNull(supplier)
    val completion = AsyncResult.incomplete<U>()
    future.whenComplete { _, ex1 ->
      if (ex1 == null) {
        try {
          vertx.runOnContext {
            try {
              completion.complete(supplier.get())
            } catch (ex3: Throwable) {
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

  override fun <U> thenConsume(
    other: AsyncResult<out U>,
    consumer: Consumer<in U>,
  ): AsyncCompletion {
    requireNonNull(other)
    requireNonNull(consumer)
    return DefaultCompletableAsyncCompletion(future.thenAccept { other.thenAccept(consumer) })
  }

  override fun <U, V> thenApply(
    other: AsyncResult<out U>,
    fn: Function<in U, out V>,
  ): AsyncResult<V> {
    requireNonNull(other)
    requireNonNull(fn)
    val asyncResult = AsyncResult.incomplete<V>()
    future.whenComplete { _, ex1 ->
      if (ex1 == null) {
        try {
          other.whenComplete { u, ex3 ->
            if (ex3 == null) {
              @Suppress("UNCHECKED_CAST")
              asyncResult.complete(fn.apply(u as U))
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

  override fun thenCombine(other: AsyncCompletion): AsyncCompletion {
    requireNonNull(other)
    val completion = AsyncCompletion.incomplete()
    future.whenComplete { _, ex1 ->
      if (ex1 == null) {
        try {
          other.whenComplete { ex3 ->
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

  override fun exceptionally(consumer: Consumer<in Throwable>): AsyncCompletion {
    requireNonNull(consumer)
    return DefaultCompletableAsyncCompletion(
      future.exceptionally { ex ->
        consumer.accept(ex)
        null
      },
    )
  }

  override fun whenComplete(consumer: Consumer<in Throwable?>): AsyncCompletion {
    requireNonNull(consumer)
    return DefaultCompletableAsyncCompletion(
      future.whenComplete { _, ex -> consumer.accept(ex) },
    )
  }

  override fun <U> handle(fn: Function<in Throwable?, out U>): AsyncResult<U> {
    requireNonNull(fn)
    return DefaultCompletableAsyncResult(future.handle { _, ex -> fn.apply(ex) })
  }

  override fun accept(consumer: Consumer<in Throwable?>): AsyncCompletion {
    requireNonNull(consumer)
    return DefaultCompletableAsyncCompletion(
      future.handle { _, ex ->
        consumer.accept(ex)
        null
      },
    )
  }

  override fun toFuture(): CompletableFuture<Void> = future
}
