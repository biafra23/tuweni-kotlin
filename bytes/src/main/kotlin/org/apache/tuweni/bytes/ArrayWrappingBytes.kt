// Copyright The Tuweni Authors
// SPDX-License-Identifier: Apache-2.0
package org.apache.tuweni.bytes

import io.vertx.core.buffer.Buffer
import java.nio.ByteBuffer
import java.security.MessageDigest
import java.util.Arrays

internal open class ArrayWrappingBytes(
  internal val bytes: ByteArray,
  internal val offset: Int,
  internal val length: Int,
) : AbstractBytes() {

  constructor(bytes: ByteArray) : this(bytes, 0, bytes.size)

  init {
    Checks.checkArgument(length >= 0, "Invalid negative length")
    if (bytes.size > 0) {
      Checks.checkElementIndex(offset, bytes.size)
    }
    Checks.checkArgument(
      offset + length <= bytes.size,
      "Provided length %s is too big: the value has only %s bytes from offset %s",
      length,
      bytes.size - offset,
      offset,
    )
  }

  override fun size(): Int = length

  override fun get(i: Int): Byte {
    Checks.checkElementIndex(i, size())
    return bytes[offset + i]
  }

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
    return if (length == Bytes32.SIZE) {
      ArrayWrappingBytes32(bytes, offset + i)
    } else {
      ArrayWrappingBytes(bytes, offset + i, length)
    }
  }

  override fun copy(): Bytes {
    if (offset == 0 && length == bytes.size) {
      return this
    }
    return ArrayWrappingBytes(toArray())
  }

  override fun mutableCopy(): MutableBytes = MutableArrayWrappingBytes(toArray())

  override fun commonPrefixLength(other: Bytes): Int {
    if (other !is ArrayWrappingBytes) {
      return super.commonPrefixLength(other)
    }
    var i = 0
    while (i < length && i < other.length && bytes[offset + i] == other.bytes[other.offset + i]) {
      i++
    }
    return i
  }

  override fun update(digest: MessageDigest) {
    digest.update(bytes, offset, length)
  }

  override fun copyTo(destination: MutableBytes, destinationOffset: Int) {
    if (destination !is MutableArrayWrappingBytes) {
      super.copyTo(destination, destinationOffset)
      return
    }
    val size = size()
    if (size == 0) {
      return
    }
    Checks.checkElementIndex(destinationOffset, destination.size())
    Checks.checkArgument(
      destination.size() - destinationOffset >= size,
      "Cannot copy %s bytes, destination has only %s bytes from index %s",
      size,
      destination.size() - destinationOffset,
      destinationOffset,
    )
    System.arraycopy(bytes, offset, destination.bytes, destination.offset + destinationOffset, size)
  }

  override fun appendTo(byteBuffer: ByteBuffer) {
    byteBuffer.put(bytes, offset, length)
  }

  override fun appendTo(buffer: Buffer) {
    buffer.appendBytes(bytes, offset, length)
  }

  override fun toArray(): ByteArray = Arrays.copyOfRange(bytes, offset, offset + length)

  override fun toArrayUnsafe(): ByteArray {
    if (offset == 0 && length == bytes.size) {
      return bytes
    }
    return toArray()
  }
}
