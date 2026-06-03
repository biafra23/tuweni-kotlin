// Copyright The Tuweni Authors
// SPDX-License-Identifier: Apache-2.0
package org.apache.tuweni.bytes

internal class MutableArrayWrappingBytes48 :
  MutableArrayWrappingBytes,
  MutableBytes48 {

  constructor(bytes: ByteArray) : this(bytes, 0)

  constructor(bytes: ByteArray, offset: Int) : super(bytes, offset, Bytes48.SIZE)

  override fun size(): Int = Bytes48.SIZE

  override fun copy(): Bytes48 = ArrayWrappingBytes48(toArray())

  override fun mutableCopy(): MutableBytes48 = MutableArrayWrappingBytes48(toArray())
}
