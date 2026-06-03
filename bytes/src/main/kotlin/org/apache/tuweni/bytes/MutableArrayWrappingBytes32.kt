// Copyright The Tuweni Authors
// SPDX-License-Identifier: Apache-2.0
package org.apache.tuweni.bytes

internal class MutableArrayWrappingBytes32 :
  MutableArrayWrappingBytes,
  MutableBytes32 {

  constructor(bytes: ByteArray) : this(bytes, 0)

  constructor(bytes: ByteArray, offset: Int) : super(bytes, offset, Bytes32.SIZE)

  override fun size(): Int = Bytes32.SIZE

  override fun copy(): Bytes32 = ArrayWrappingBytes32(toArray())

  override fun mutableCopy(): MutableBytes32 = MutableArrayWrappingBytes32(toArray())
}
