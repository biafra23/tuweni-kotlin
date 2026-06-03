// Copyright The Tuweni Authors
// SPDX-License-Identifier: Apache-2.0
package org.apache.tuweni.bytes

import java.util.Arrays

/**
 * A Bytes value with just one constant value throughout. Ideal to avoid allocating large byte
 * arrays filled with the same byte.
 */
internal class ConstantBytes32Value(private val value: Byte) : AbstractBytes(), Bytes32 {

  override fun size(): Int = 32

  override fun get(i: Int): Byte = this.value

  override fun slice(i: Int, length: Int): Bytes {
    if (length == 32) {
      return this
    }
    return ConstantBytesValue(this.value, length)
  }

  override fun copy(): Bytes32 = ConstantBytes32Value(this.value)

  override fun mutableCopy(): MutableBytes32 {
    val mutable = ByteArray(32)
    Arrays.fill(mutable, this.value)
    return MutableArrayWrappingBytes32(mutable)
  }
}
