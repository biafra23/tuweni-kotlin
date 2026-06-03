// Copyright The Tuweni Authors
// SPDX-License-Identifier: Apache-2.0
package org.apache.tuweni.bytes

internal class ArrayWrappingBytes32 :
  ArrayWrappingBytes,
  Bytes32 {

  constructor(bytes: ByteArray) : super(checkLength(bytes), 0, Bytes32.SIZE)

  constructor(bytes: ByteArray, offset: Int) : super(checkLength(bytes, offset), offset, Bytes32.SIZE)

  override fun size(): Int = Bytes32.SIZE

  override fun copy(): Bytes32 {
    if (offset == 0 && length == bytes.size) {
      return this
    }
    return ArrayWrappingBytes32(toArray())
  }

  override fun mutableCopy(): MutableBytes32 = MutableArrayWrappingBytes32(toArray())

  companion object {
    private fun checkLength(bytes: ByteArray): ByteArray {
      Checks.checkArgument(bytes.size == Bytes32.SIZE, "Expected %s bytes but got %s", Bytes32.SIZE, bytes.size)
      return bytes
    }

    private fun checkLength(bytes: ByteArray, offset: Int): ByteArray {
      Checks.checkArgument(
        bytes.size - offset >= Bytes32.SIZE,
        "Expected at least %s bytes from offset %s but got only %s",
        Bytes32.SIZE,
        offset,
        bytes.size - offset,
      )
      return bytes
    }
  }
}
