// Copyright The Tuweni Authors
// SPDX-License-Identifier: Apache-2.0
package org.apache.tuweni.bytes

/** A mutable [Bytes32], that is a mutable [Bytes] value of exactly 32 bytes. */
interface MutableBytes32 : MutableBytes, Bytes32 {

  companion object {

    /** Create a new mutable 32 bytes value. */
    @JvmStatic
    fun create(): MutableBytes32 = MutableArrayWrappingBytes32(ByteArray(Bytes32.SIZE))

    /** Wrap a 32 bytes array as a mutable 32 bytes value. */
    @JvmStatic
    fun wrap(value: ByteArray): MutableBytes32 {
      Checks.checkNotNull(value)
      return MutableArrayWrappingBytes32(value)
    }

    /** Wrap a the provided array as a [MutableBytes32]. */
    @JvmStatic
    fun wrap(value: ByteArray, offset: Int): MutableBytes32 {
      Checks.checkNotNull(value)
      return MutableArrayWrappingBytes32(value, offset)
    }

    /** Wrap a the provided value, which must be of size 32, as a [MutableBytes32]. */
    @JvmStatic
    fun wrap(value: MutableBytes): MutableBytes32 {
      Checks.checkNotNull(value)
      if (value is MutableBytes32) {
        return value
      }
      return DelegatingMutableBytes32.delegateTo(value)
    }

    /** Wrap a slice/sub-part of the provided value as a [MutableBytes32]. */
    @JvmStatic
    fun wrap(value: MutableBytes, offset: Int): MutableBytes32 {
      Checks.checkNotNull(value)
      if (value is MutableBytes32) {
        return value
      }
      val slice = value.mutableSlice(offset, Bytes32.SIZE)
      if (slice is MutableBytes32) {
        return slice
      }
      return DelegatingMutableBytes32.delegateTo(slice)
    }
  }
}
