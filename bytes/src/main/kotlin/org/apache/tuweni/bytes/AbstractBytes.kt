// Copyright The Tuweni Authors
// SPDX-License-Identifier: Apache-2.0
package org.apache.tuweni.bytes

/**
 * An abstract [Bytes] value that provides implementations of [equals], [hashCode] and [toString].
 */
abstract class AbstractBytes : Bytes {

  private var hashCode: Int? = null

  /**
   * Compare this value and the provided one for equality.
   *
   * Two [Bytes] values are equal is they have contain the exact same bytes.
   */
  override fun equals(obj: Any?): Boolean {
    if (obj === this) {
      return true
    }
    if (obj !is Bytes) {
      return false
    }
    if (this.size() != obj.size()) {
      return false
    }
    for (i in 0 until size()) {
      if (this.get(i) != obj.get(i)) {
        return false
      }
    }
    return true
  }

  protected open fun computeHashcode(): Int {
    var result = 1
    for (i in 0 until size()) {
      result = 31 * result + get(i)
    }
    return result
  }

  override fun hashCode(): Int {
    if (this.hashCode == null) {
      this.hashCode = computeHashcode()
    }
    return this.hashCode!!
  }

  override fun toString(): String = toHexString()

  companion object {
    internal const val HEX_CODE_AS_STRING: String = "0123456789abcdef"
    internal val HEX_CODE: CharArray = HEX_CODE_AS_STRING.toCharArray()
  }
}
