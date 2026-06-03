// Copyright The Tuweni Authors
// SPDX-License-Identifier: Apache-2.0
package org.apache.tuweni.bytes

import java.util.Arrays

/**
 * A Bytes value with just one constant value throughout. Ideal to avoid allocating large byte
 * arrays filled with the same byte.
 */
internal class ConstantBytesValue(private val value: Byte, private val size: Int) : AbstractBytes() {

  override fun size(): Int = this.size

  override fun get(i: Int): Byte = this.value

  override fun slice(i: Int, length: Int): Bytes = ConstantBytesValue(this.value, length)

  override fun copy(): Bytes = ConstantBytesValue(this.value, this.size)

  override fun mutableCopy(): MutableBytes {
    val mutable = ByteArray(this.size)
    Arrays.fill(mutable, this.value)
    return MutableArrayWrappingBytes(mutable)
  }
}
