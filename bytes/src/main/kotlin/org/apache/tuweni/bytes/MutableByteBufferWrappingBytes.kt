// Copyright The Tuweni Authors
// SPDX-License-Identifier: Apache-2.0
package org.apache.tuweni.bytes

import java.nio.ByteBuffer

internal class MutableByteBufferWrappingBytes :
  ByteBufferWrappingBytes,
  MutableBytes {

  constructor(byteBuffer: ByteBuffer) : super(byteBuffer)

  constructor(byteBuffer: ByteBuffer, offset: Int, length: Int) : super(byteBuffer, offset, length)

  override fun setInt(i: Int, value: Int) {
    byteBuffer.putInt(offset + i, value)
  }

  override fun setLong(i: Int, value: Long) {
    byteBuffer.putLong(offset + i, value)
  }

  override fun set(i: Int, b: Byte) {
    byteBuffer.put(offset + i, b)
  }

  override fun set(offset: Int, bytes: Bytes) {
    val byteArray = bytes.toArrayUnsafe()
    var byteIndex = 0
    var thisIndex = this.offset + offset
    val end = byteArray.size
    while (byteIndex < end) {
      byteBuffer.put(thisIndex, byteArray[byteIndex])
      thisIndex++
      byteIndex++
    }
  }

  override fun mutableSlice(i: Int, length: Int): MutableBytes {
    if (i == 0 && length == this.length) {
      return this
    }
    if (length == 0) {
      return MutableBytes.EMPTY
    }
    Checks.checkElementIndex(i, this.length)
    Checks.checkArgument(
      i + length <= this.length,
      "Provided length %s is too big: the value has size %s and has only %s bytes from %s",
      length,
      this.length,
      this.length - i,
      i,
    )
    return MutableByteBufferWrappingBytes(byteBuffer, offset + i, length)
  }

  override fun copy(): Bytes = ArrayWrappingBytes(toArray())

  override fun hashCode(): Int = computeHashcode()
}
