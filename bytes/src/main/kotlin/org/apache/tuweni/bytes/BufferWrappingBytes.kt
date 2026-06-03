// Copyright The Tuweni Authors
// SPDX-License-Identifier: Apache-2.0
package org.apache.tuweni.bytes

import io.vertx.core.buffer.Buffer

internal open class BufferWrappingBytes : AbstractBytes {

  protected val buffer: Buffer

  constructor(buffer: Buffer) {
    this.buffer = buffer
  }

  constructor(buffer: Buffer, offset: Int, length: Int) {
    Checks.checkArgument(length >= 0, "Invalid negative length")
    val bufferLength = buffer.length()
    Checks.checkElementIndex(offset, bufferLength + 1)
    Checks.checkArgument(
      offset + length <= bufferLength,
      "Provided length %s is too big: the buffer has size %s and has only %s bytes from %s",
      length,
      bufferLength,
      bufferLength - offset,
      offset,
    )

    this.buffer = if (offset == 0 && length == bufferLength) {
      buffer
    } else {
      buffer.slice(offset, offset + length)
    }
  }

  override fun size(): Int = buffer.length()

  override fun get(i: Int): Byte = buffer.getByte(i)

  override fun getInt(i: Int): Int = buffer.getInt(i)

  override fun getLong(i: Int): Long = buffer.getLong(i)

  override fun slice(i: Int, length: Int): Bytes {
    val size = buffer.length()
    if (i == 0 && length == size) {
      return this
    }
    if (length == 0) {
      return Bytes.EMPTY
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
    return BufferWrappingBytes(buffer.slice(i, i + length))
  }

  override fun copy(): Bytes = Bytes.wrap(toArray())

  override fun mutableCopy(): MutableBytes = MutableBytes.wrap(toArray())

  override fun appendTo(buffer: Buffer) {
    buffer.appendBuffer(this.buffer)
  }

  override fun toArray(): ByteArray = buffer.bytes
}
