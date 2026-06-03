// Copyright The Tuweni Authors
// SPDX-License-Identifier: Apache-2.0
package org.apache.tuweni.bytes

import io.netty.buffer.ByteBuf

internal class MutableByteBufWrappingBytes :
  ByteBufWrappingBytes,
  MutableBytes {

  constructor(buffer: ByteBuf) : super(buffer)

  constructor(buffer: ByteBuf, offset: Int, length: Int) : super(buffer, offset, length)

  override fun clear() {
    byteBuf.setZero(0, byteBuf.capacity())
  }

  override fun set(i: Int, b: Byte) {
    byteBuf.setByte(i, b.toInt())
  }

  override fun set(offset: Int, bytes: Bytes) {
    val byteArray = bytes.toArrayUnsafe()
    byteBuf.setBytes(offset, byteArray)
  }

  override fun setInt(i: Int, value: Int) {
    byteBuf.setInt(i, value)
  }

  override fun setLong(i: Int, value: Long) {
    byteBuf.setLong(i, value)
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
    return MutableByteBufWrappingBytes(byteBuf.slice(i, length))
  }

  override fun copy(): Bytes = Bytes.wrap(toArray())

  override fun mutableCopy(): MutableBytes = MutableBytes.wrap(toArray())

  override fun hashCode(): Int = computeHashcode()
}
