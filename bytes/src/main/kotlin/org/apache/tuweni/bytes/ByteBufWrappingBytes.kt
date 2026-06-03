// Copyright The Tuweni Authors
// SPDX-License-Identifier: Apache-2.0
@file:Suppress("DEPRECATION")

package org.apache.tuweni.bytes

import io.netty.buffer.ByteBuf
import io.vertx.core.buffer.Buffer

internal open class ByteBufWrappingBytes : AbstractBytes {

  protected val byteBuf: ByteBuf

  constructor(byteBuf: ByteBuf) {
    this.byteBuf = byteBuf
  }

  constructor(byteBuf: ByteBuf, offset: Int, length: Int) {
    Checks.checkArgument(length >= 0, "Invalid negative length")
    val bufferLength = byteBuf.capacity()
    Checks.checkElementIndex(offset, bufferLength + 1)
    Checks.checkArgument(
      offset + length <= bufferLength,
      "Provided length %s is too big: the buffer has size %s and has only %s bytes from %s",
      length,
      bufferLength,
      bufferLength - offset,
      offset,
    )

    this.byteBuf = if (offset == 0 && length == bufferLength) {
      byteBuf
    } else {
      byteBuf.slice(offset, length)
    }
  }

  override fun size(): Int = byteBuf.capacity()

  override fun get(i: Int): Byte = byteBuf.getByte(i)

  override fun getInt(i: Int): Int = byteBuf.getInt(i)

  override fun getLong(i: Int): Long = byteBuf.getLong(i)

  override fun slice(i: Int, length: Int): Bytes {
    val size = byteBuf.capacity()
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
    return ByteBufWrappingBytes(byteBuf.slice(i, length))
  }

  override fun copy(): Bytes = Bytes.wrap(toArray())

  override fun mutableCopy(): MutableBytes = MutableBytes.wrap(toArray())

  override fun appendTo(buffer: Buffer) {
    buffer.appendBuffer(Buffer.buffer(this.byteBuf))
  }

  override fun toArray(): ByteArray {
    val size = byteBuf.capacity()
    val array = ByteArray(size)
    byteBuf.getBytes(0, array)
    return array
  }
}
