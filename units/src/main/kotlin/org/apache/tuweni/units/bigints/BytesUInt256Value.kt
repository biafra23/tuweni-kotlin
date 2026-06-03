// Copyright The Tuweni Authors
// SPDX-License-Identifier: Apache-2.0
package org.apache.tuweni.units.bigints

import org.apache.tuweni.bytes.Bytes
import org.apache.tuweni.bytes.Bytes32
import java.math.BigInteger

interface BytesUInt256Value<T : UInt256Value<T>> : Bytes32, UInt256Value<T> {

  override fun toLong(): Long = (this as Bytes32).toLong()

  override fun toHexString(): String = (this as Bytes32).toHexString()

  override fun toShortHexString(): String = (this as Bytes).toShortHexString()

  override fun toBigInteger(): BigInteger = (this as UInt256Value<T>).toBigInteger()

  override fun numberOfLeadingZeros(): Int = (this as Bytes).numberOfLeadingZeros()

  override fun isZero(): Boolean = (this as Bytes).isZero()

  override fun bitLength(): Int = (this as Bytes).bitLength()
}
