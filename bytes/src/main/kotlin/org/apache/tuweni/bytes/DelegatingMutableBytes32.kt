// Copyright The Tuweni Authors
// SPDX-License-Identifier: Apache-2.0
package org.apache.tuweni.bytes

class DelegatingMutableBytes32 private constructor(delegate: MutableBytes) :
  DelegatingMutableBytes(delegate),
  MutableBytes32 {

  override fun size(): Int = Bytes32.SIZE

  override fun copy(): Bytes32 = Bytes32.wrap(delegate.toArray())

  override fun mutableCopy(): MutableBytes32 = MutableBytes32.wrap(delegate.toArray())

  companion object {
    @JvmStatic
    fun delegateTo(value: MutableBytes): MutableBytes32 {
      Checks.checkArgument(value.size() == Bytes32.SIZE, "Expected %s bytes but got %s", Bytes32.SIZE, value.size())
      return DelegatingMutableBytes32(value)
    }
  }
}
