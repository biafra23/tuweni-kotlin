// Copyright The Tuweni Authors
// SPDX-License-Identifier: Apache-2.0
package org.apache.tuweni.bytes

import java.nio.ByteBuffer

internal open class ByteBufferWrappingBytes32(
  byteBuffer: ByteBuffer,
  offset: Int,
  length: Int,
) : ByteBufferWrappingBytes(byteBuffer, offset, length), Bytes32 {

  constructor(byteBuffer: ByteBuffer) : this(byteBuffer, 0, byteBuffer.limit())

  init {
    Checks.checkArgument(length == Bytes32.SIZE, "Expected %s bytes but got %s", Bytes32.SIZE, length)
  }

  override fun size(): Int = Bytes32.SIZE

  override fun copy(): Bytes32 {
    if (offset == 0 && length == byteBuffer.limit()) {
      return this
    }
    return ArrayWrappingBytes32(toArray())
  }

  override fun mutableCopy(): MutableBytes32 = MutableArrayWrappingBytes32(toArray())
}
