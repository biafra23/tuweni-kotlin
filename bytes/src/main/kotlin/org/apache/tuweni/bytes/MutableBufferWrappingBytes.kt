// Copyright The Tuweni Authors
// SPDX-License-Identifier: Apache-2.0
package org.apache.tuweni.bytes

import io.vertx.core.buffer.Buffer

internal class MutableBufferWrappingBytes :
  BufferWrappingBytes,
  MutableBytes {

  constructor(buffer: Buffer) : super(buffer)

  constructor(buffer: Buffer, offset: Int, length: Int) : super(buffer, offset, length)

  override fun set(i: Int, b: Byte) {
    buffer.setByte(i, b)
  }

  override fun set(offset: Int, bytes: Bytes) {
    val byteArray = bytes.toArrayUnsafe()
    buffer.setBytes(offset, byteArray)
  }

  override fun setInt(i: Int, value: Int) {
    buffer.setInt(i, value)
  }

  override fun setLong(i: Int, value: Long) {
    buffer.setLong(i, value)
  }

  override fun mutableSlice(i: Int, length: Int): MutableBytes {
    val size = size()
    if (i == 0 && length == size) {
      return this
    }
    if (length == 0) {
      return MutableBytes.EMPTY
    }
    Checks.checkElementIndex(i, size)
    Checks.checkArgument(
      i + length <= size,
      "Provided length %s is too big: the value has size %s and has only %s bytes from %s",
      length,
      size,
      size - i,
      i,
    )
    return MutableBufferWrappingBytes(buffer.slice(i, i + length))
  }

  override fun copy(): Bytes = Bytes.wrap(toArray())

  override fun mutableCopy(): MutableBytes = MutableBytes.wrap(toArray())

  override fun hashCode(): Int = computeHashcode()
}
