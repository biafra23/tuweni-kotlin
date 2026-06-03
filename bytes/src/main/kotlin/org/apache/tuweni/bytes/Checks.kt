// Copyright The Tuweni Authors
// SPDX-License-Identifier: Apache-2.0
package org.apache.tuweni.bytes

internal object Checks {

  fun checkNotNull(`object`: Any?) {
    if (`object` == null) {
      throw NullPointerException("argument cannot be null")
    }
  }

  fun checkElementIndex(index: Int, size: Int) {
    if (index < 0 || index >= size) {
      throw IndexOutOfBoundsException("index is out of bounds")
    }
  }

  fun checkArgument(condition: Boolean, message: String, vararg args: Any?) {
    if (!condition) {
      throw IllegalArgumentException(String.format(message, *args))
    }
  }

  fun checkArgument(condition: Boolean, message: String) {
    if (!condition) {
      throw IllegalArgumentException(message)
    }
  }
}
