// Copyright The Tuweni Authors
// SPDX-License-Identifier: Apache-2.0
package org.apache.tuweni.bytes

/** A mutable [Bytes48], that is a mutable [Bytes] value of exactly 48 bytes. */
interface MutableBytes48 : MutableBytes, Bytes48 {

  companion object {

    /** Create a new mutable 48 bytes value. */
    @JvmStatic
    fun create(): MutableBytes48 = MutableArrayWrappingBytes48(ByteArray(Bytes48.SIZE))

    /** Wrap a 48 bytes array as a mutable 48 bytes value. */
    @JvmStatic
    fun wrap(value: ByteArray): MutableBytes48 {
      Checks.checkNotNull(value)
      return MutableArrayWrappingBytes48(value)
    }

    /** Wrap a the provided array as a [MutableBytes48]. */
    @JvmStatic
    fun wrap(value: ByteArray, offset: Int): MutableBytes48 {
      Checks.checkNotNull(value)
      return MutableArrayWrappingBytes48(value, offset)
    }

    /** Wrap a the provided value, which must be of size 48, as a [MutableBytes48]. */
    @JvmStatic
    fun wrap(value: MutableBytes): MutableBytes48 {
      Checks.checkNotNull(value)
      if (value is MutableBytes48) {
        return value
      }
      return DelegatingMutableBytes48.delegateTo(value)
    }

    /** Wrap a slice/sub-part of the provided value as a [MutableBytes48]. */
    @JvmStatic
    fun wrap(value: MutableBytes, offset: Int): MutableBytes48 {
      Checks.checkNotNull(value)
      if (value is MutableBytes48) {
        return value
      }
      val slice = value.mutableSlice(offset, Bytes48.SIZE)
      if (slice is MutableBytes48) {
        return slice
      }
      return DelegatingMutableBytes48.delegateTo(slice)
    }
  }
}
