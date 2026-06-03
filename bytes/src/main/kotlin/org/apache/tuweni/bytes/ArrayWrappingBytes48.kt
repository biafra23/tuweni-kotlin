// Copyright The Tuweni Authors
// SPDX-License-Identifier: Apache-2.0
package org.apache.tuweni.bytes

internal class ArrayWrappingBytes48 :
  ArrayWrappingBytes,
  Bytes48 {

  constructor(bytes: ByteArray) : super(checkLength(bytes), 0, Bytes48.SIZE)

  constructor(bytes: ByteArray, offset: Int) : super(checkLength(bytes, offset), offset, Bytes48.SIZE)

  override fun size(): Int = Bytes48.SIZE

  override fun copy(): Bytes48 {
    if (offset == 0 && length == bytes.size) {
      return this
    }
    return ArrayWrappingBytes48(toArray())
  }

  override fun mutableCopy(): MutableBytes48 = MutableArrayWrappingBytes48(toArray())

  companion object {
    private fun checkLength(bytes: ByteArray): ByteArray {
      Checks.checkArgument(bytes.size == Bytes48.SIZE, "Expected %s bytes but got %s", Bytes48.SIZE, bytes.size)
      return bytes
    }

    private fun checkLength(bytes: ByteArray, offset: Int): ByteArray {
      Checks.checkArgument(
        bytes.size - offset >= Bytes48.SIZE,
        "Expected at least %s bytes from offset %s but got only %s",
        Bytes48.SIZE,
        offset,
        bytes.size - offset,
      )
      return bytes
    }
  }
}
