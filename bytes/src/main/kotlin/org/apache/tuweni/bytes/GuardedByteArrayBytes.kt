// Copyright The Tuweni Authors
// SPDX-License-Identifier: Apache-2.0
package org.apache.tuweni.bytes

import io.vertx.core.buffer.Buffer
import org.identityconnectors.common.security.GuardedByteArray
import java.nio.ByteBuffer
import java.security.MessageDigest
import java.util.concurrent.atomic.AtomicReference

internal open class GuardedByteArrayBytes : AbstractBytes {

  protected val bytes: GuardedByteArray
  protected val offset: Int
  protected val length: Int

  constructor(bytes: ByteArray) : this(bytes, 0, bytes.size)

  constructor(bytes: ByteArray, offset: Int, length: Int) {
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

    this.bytes = GuardedByteArray(bytes)
    this.bytes.makeReadOnly()
    this.offset = offset
    this.length = length
  }

  override fun size(): Int = length

  override fun get(i: Int): Byte {
    Checks.checkElementIndex(i, size())
    val b = AtomicReference<Byte>()
    bytes.access { data -> b.set(data[offset + i]) }
    return b.get()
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
    val clearBytes = AtomicReference<ByteArray>()
    bytes.access { data ->
      val result = ByteArray(length)
      System.arraycopy(data, offset + i, result, 0, length)
      clearBytes.set(result)
    }

    return if (length == Bytes32.SIZE) {
      ArrayWrappingBytes32(clearBytes.get())
    } else {
      ArrayWrappingBytes(clearBytes.get(), 0, length)
    }
  }

  override fun copy(): Bytes = ArrayWrappingBytes(toArray())

  override fun mutableCopy(): MutableBytes = MutableArrayWrappingBytes(toArray())

  override fun update(digest: MessageDigest) {
    digest.update(toArray(), offset, length)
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
    System.arraycopy(toArray(), offset, destination.bytes, destination.offset + destinationOffset, size)
  }

  override fun appendTo(byteBuffer: ByteBuffer) {
    byteBuffer.put(toArray(), offset, length)
  }

  override fun appendTo(buffer: Buffer) {
    buffer.appendBytes(toArray(), offset, length)
  }

  override fun equals(obj: Any?): Boolean {
    if (obj === this) {
      return true
    }
    if (obj !is GuardedByteArrayBytes) {
      return super.equals(obj)
    }
    if (length != obj.length) {
      return false
    }
    for (i in 0 until length) {
      if (get(offset + i) != obj.get(obj.offset + i)) {
        return false
      }
    }
    return true
  }

  override fun hashCode(): Int {
    var result = 1
    val size = size()
    for (i in 0 until size) {
      result = 31 * result + get(offset + i)
    }
    return result
  }

  override fun toArray(): ByteArray {
    val clearBytes = AtomicReference<ByteArray>()
    bytes.access { data ->
      val result = ByteArray(length)
      System.arraycopy(data, offset, result, 0, length)
      clearBytes.set(result)
    }
    return clearBytes.get()
  }

  override fun toArrayUnsafe(): ByteArray = toArray()
}
