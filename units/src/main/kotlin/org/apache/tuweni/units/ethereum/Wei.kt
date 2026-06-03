// Copyright The Tuweni Authors
// SPDX-License-Identifier: Apache-2.0
package org.apache.tuweni.units.ethereum

import org.apache.tuweni.units.bigints.BaseUInt256Value
import org.apache.tuweni.units.bigints.UInt256
import java.math.BigInteger

/** A unit measure of Wei as used by the Ethereum VM. */
class Wei : BaseUInt256Value<Wei> {

  private constructor(bytes: UInt256) : super(bytes, ::Wei)

  private constructor(value: Long) : super(value, ::Wei)

  private constructor(value: BigInteger) : super(value, ::Wei)

  companion object {
    private const val MAX_CONSTANT: Int = 64
    private val BI_MAX_CONSTANT: BigInteger = BigInteger.valueOf(MAX_CONSTANT.toLong())
    private val UINT256_MAX_CONSTANT: UInt256 = UInt256.valueOf(MAX_CONSTANT.toLong())
    private val CONSTANTS: Array<Wei?> = arrayOfNulls(MAX_CONSTANT + 1)

    init {
      CONSTANTS[0] = Wei(UInt256.ZERO)
      for (i in 1..MAX_CONSTANT) {
        CONSTANTS[i] = Wei(i.toLong())
      }
    }

    @JvmField
    val ZERO: Wei = valueOf(0)

    /**
     * Return a [Wei] containing the specified value from an ETH
     */
    @JvmStatic
    fun fromEth(ethValue: Long): Wei = valueOf(ethValue * Math.pow(10.0, 18.0).toLong())

    /**
     * Return a [Wei] containing the specified value.
     */
    @JvmStatic
    fun valueOf(value: UInt256): Wei {
      if (value.compareTo(UINT256_MAX_CONSTANT) <= 0) {
        return CONSTANTS[value.intValue()]!!
      }
      return Wei(value)
    }

    /**
     * Return a [Wei] containing the specified value.
     * @throws IllegalArgumentException If the value is negative.
     */
    @JvmStatic
    fun valueOf(value: Long): Wei {
      require(value >= 0) { "Argument must be positive" }
      if (value <= MAX_CONSTANT) {
        return CONSTANTS[value.toInt()]!!
      }
      return Wei(value)
    }

    /**
     * Return a [Wei] containing the specified value.
     * @throws IllegalArgumentException If the value is negative.
     */
    @JvmStatic
    fun valueOf(value: BigInteger): Wei {
      require(value.signum() >= 0) { "Argument must be positive" }
      if (value.compareTo(BI_MAX_CONSTANT) <= 0) {
        return CONSTANTS[value.toInt()]!!
      }
      return Wei(value)
    }
  }
}
