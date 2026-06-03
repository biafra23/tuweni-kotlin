// Copyright The Tuweni Authors
// SPDX-License-Identifier: Apache-2.0
package org.apache.tuweni.bytes

class DelegatingMutableBytes48 private constructor(delegate: MutableBytes) :
  DelegatingMutableBytes(delegate),
  MutableBytes48 {

  override fun size(): Int = Bytes48.SIZE

  override fun copy(): Bytes48 = Bytes48.wrap(delegate.toArray())

  override fun mutableCopy(): MutableBytes48 = MutableBytes48.wrap(delegate.toArray())

  companion object {
    @JvmStatic
    fun delegateTo(value: MutableBytes): MutableBytes48 {
      Checks.checkArgument(value.size() == Bytes48.SIZE, "Expected %s bytes but got %s", Bytes48.SIZE, value.size())
      return DelegatingMutableBytes48(value)
    }
  }
}
