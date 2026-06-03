// Copyright The Tuweni Authors
// SPDX-License-Identifier: Apache-2.0
package org.apache.tuweni.rlp

import org.apache.tuweni.bytes.Bytes
import org.apache.tuweni.units.bigints.UInt256
import java.math.BigInteger
import java.util.function.Consumer

internal open class DelegatingRLPWriter<T : AccumulatingRLPWriter>(
  protected val delegate: T,
) : RLPWriter {

  override fun writeRLP(value: Bytes) {
    delegate.writeRLP(value)
  }

  override fun writeValue(value: Bytes) {
    delegate.writeValue(value)
  }

  override fun writeByteArray(value: ByteArray) {
    delegate.writeByteArray(value)
  }

  override fun writeByte(value: Byte) {
    delegate.writeByte(value)
  }

  override fun writeInt(value: Int) {
    delegate.writeInt(value)
  }

  override fun writeLong(value: Long) {
    delegate.writeLong(value)
  }

  override fun writeUInt256(value: UInt256) {
    delegate.writeUInt256(value)
  }

  override fun writeBigInteger(value: BigInteger) {
    delegate.writeBigInteger(value)
  }

  override fun writeString(str: String) {
    delegate.writeString(str)
  }

  override fun writeList(fn: Consumer<RLPWriter>) {
    delegate.writeList(fn)
  }
}
