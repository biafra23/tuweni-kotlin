// Copyright The Tuweni Authors
// SPDX-License-Identifier: Apache-2.0
package org.apache.tuweni.units.bigints

/** Static utility methods on UInt384 values. */
object UInt384s {
  /**
   * Returns the maximum of two UInt384 values.
   *
   * @param v1 The first value.
   * @param v2 The second value.
   * @return The maximum of `v1` and `v2`.
   * @param <T> The concrete type of the two values.
   */
  @JvmStatic
  fun <T : UInt384Value<T>> max(v1: T, v2: T): T = if (v1.compareTo(v2) >= 0) v1 else v2

  /**
   * Returns the minimum of two UInt384 values.
   *
   * @param v1 The first value.
   * @param v2 The second value.
   * @return The minimum of `v1` and `v2`.
   * @param <T> The concrete type of the two values.
   */
  @JvmStatic
  fun <T : UInt384Value<T>> min(v1: T, v2: T): T = if (v1.compareTo(v2) < 0) v1 else v2
}
