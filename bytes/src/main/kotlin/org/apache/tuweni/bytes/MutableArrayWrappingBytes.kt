// Copyright The Tuweni Authors
// SPDX-License-Identifier: Apache-2.0
package org.apache.tuweni.bytes

import java.util.Arrays

internal open class MutableArrayWrappingBytes :
  ArrayWrappingBytes,
  MutableBytes {

  constructor(bytes: ByteArray) : super(bytes)

  constructor(bytes: ByteArray, offset: Int, length: Int) : super(bytes, offset, length)

  override fun set(i: Int, b: Byte) {
    Checks.checkElementIndex(i, length)
    bytes[offset + i] = b
  }

  override fun set(offset: Int, bytes: Bytes) {
    val bytesArray = bytes.toArrayUnsafe()
    System.arraycopy(bytesArray, 0, this.bytes, this.offset + offset, bytesArray.size)
  }

  override fun increment(): MutableBytes {
    for (i in length - 1 downTo offset) {
      if (bytes[i] == 0xFF.toByte()) {
        bytes[i] = 0x00.toByte()
      } else {
        bytes[i]++
        break
      }
    }
    return this
  }

  override fun decrement(): MutableBytes {
    for (i in length - 1 downTo offset) {
      if (bytes[i] == 0x00.toByte()) {
        bytes[i] = 0xFF.toByte()
      } else {
        bytes[i]--
        break
      }
    }
    return this
  }

  override fun mutableSlice(i: Int, length: Int): MutableBytes {
    if (i == 0 && length == this.length) return this
    if (length == 0) return MutableBytes.EMPTY

    Checks.checkElementIndex(i, this.length)
    Checks.checkArgument(
      i + length <= this.length,
      "Specified length %s is too large: the value has size %s and has only %s bytes from %s",
      length,
      this.length,
      this.length - i,
      i,
    )
    return if (length == Bytes32.SIZE) {
      MutableArrayWrappingBytes32(bytes, offset + i)
    } else {
      MutableArrayWrappingBytes(bytes, offset + i, length)
    }
  }

  override fun fill(b: Byte) {
    Arrays.fill(bytes, offset, offset + length, b)
  }

  override fun copy(): Bytes = ArrayWrappingBytes(toArray())

  override fun hashCode(): Int = computeHashcode()
}
