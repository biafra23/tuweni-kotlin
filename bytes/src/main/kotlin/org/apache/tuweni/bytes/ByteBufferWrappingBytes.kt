// Copyright The Tuweni Authors
// SPDX-License-Identifier: Apache-2.0
package org.apache.tuweni.bytes

import java.nio.ByteBuffer
import java.util.Arrays

internal open class ByteBufferWrappingBytes(
  protected val byteBuffer: ByteBuffer,
  protected val offset: Int,
  protected val length: Int,
) : AbstractBytes() {

  constructor(byteBuffer: ByteBuffer) : this(byteBuffer, 0, byteBuffer.limit())

  init {
    Checks.checkArgument(length >= 0, "Invalid negative length")
    val bufferLength = byteBuffer.capacity()
    if (bufferLength > 0) {
      Checks.checkElementIndex(offset, bufferLength)
    }
    Checks.checkArgument(
      offset + length <= bufferLength,
      "Provided length %s is too big: the value has only %s bytes from offset %s",
      length,
      bufferLength - offset,
      offset,
    )
  }

  override fun size(): Int = length

  override fun getInt(i: Int): Int = byteBuffer.getInt(offset + i)

  override fun getLong(i: Int): Long = byteBuffer.getLong(offset + i)

  override fun get(i: Int): Byte = byteBuffer.get(offset + i)

  override fun slice(i: Int, length: Int): Bytes {
    if (i == 0 && length == this.length) {
      return this
    }
    if (length == 0) {
      return Bytes.EMPTY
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
    if (length == 32) {
      return ByteBufferWrappingBytes32(byteBuffer, offset + i, length)
    }
    return ByteBufferWrappingBytes(byteBuffer, offset + i, length)
  }

  override fun copy(): Bytes {
    if (offset == 0 && length == byteBuffer.limit()) {
      return this
    }
    return ArrayWrappingBytes(toArray())
  }

  override fun mutableCopy(): MutableBytes = MutableArrayWrappingBytes(toArray())

  override fun appendTo(byteBuffer: ByteBuffer) {
    byteBuffer.put(this.byteBuffer)
  }

  override fun toArray(): ByteArray {
    if (!byteBuffer.hasArray()) {
      return super.toArray()
    }
    val arrayOffset = byteBuffer.arrayOffset()
    return Arrays.copyOfRange(
      byteBuffer.array(),
      arrayOffset + offset,
      arrayOffset + offset + length,
    )
  }

  override fun toArrayUnsafe(): ByteArray {
    if (!byteBuffer.hasArray()) {
      return toArray()
    }
    val array = byteBuffer.array()
    if (array.size != length || byteBuffer.arrayOffset() != 0) {
      return toArray()
    }
    return array
  }
}
