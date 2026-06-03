// Copyright The Tuweni Authors
// SPDX-License-Identifier: Apache-2.0
package org.apache.tuweni.io

import java.util.Enumeration
import java.util.Objects.requireNonNull
import java.util.Spliterator
import java.util.Spliterators
import java.util.function.Consumer
import java.util.stream.Stream
import java.util.stream.StreamSupport

/** Utilities for working with streams. */
object Streams {

  /**
   * Stream an [Enumeration].
   *
   * @param enumeration The enumeration.
   * @param T The type of objects in the enumeration.
   * @return A stream over the enumeration.
   */
  @JvmStatic
  @Suppress("JdkObsolete")
  fun <T> enumerationStream(enumeration: Enumeration<T>): Stream<T> {
    requireNonNull(enumeration)
    return StreamSupport.stream(
      object : Spliterators.AbstractSpliterator<T>(Long.MAX_VALUE, Spliterator.ORDERED) {
        override fun tryAdvance(action: Consumer<in T>): Boolean {
          if (enumeration.hasMoreElements()) {
            action.accept(enumeration.nextElement())
            return true
          }
          return false
        }
      },
      false,
    )
  }
}
