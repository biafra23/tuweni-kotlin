// Copyright The Tuweni Authors
// SPDX-License-Identifier: Apache-2.0
package org.apache.tuweni.units.ethereum

import org.apache.tuweni.units.bigints.BaseUInt256Value
import org.apache.tuweni.units.bigints.UInt256
import java.math.BigInteger

/** A unit measure of Gas as used by the Ethereum VM. */
class Gas : BaseUInt256Value<Gas> {

  private constructor(bytes: UInt256) : super(bytes, ::Gas)

  private constructor(value: Long) : super(value, ::Gas)

  companion object {
    private const val MAX_CONSTANT: Int = 64
    private val BI_MAX_CONSTANT: BigInteger = BigInteger.valueOf(MAX_CONSTANT.toLong())
    private val UINT256_MAX_CONSTANT: UInt256 = UInt256.valueOf(MAX_CONSTANT.toLong())
    private val CONSTANTS: Array<Gas?> = arrayOfNulls(MAX_CONSTANT + 1)

    init {
      CONSTANTS[0] = Gas(UInt256.ZERO)
      for (i in 1..MAX_CONSTANT) {
        CONSTANTS[i] = Gas(i.toLong())
      }
    }

    @JvmField
    val ZERO: Gas = valueOf(0)

    @JvmField
    val MAX: Gas = valueOf(Long.MAX_VALUE)

    /**
     * Return a [Gas] containing the specified value.
     */
    @JvmStatic
    fun valueOf(value: UInt256): Gas {
      if (value.compareTo(UINT256_MAX_CONSTANT) <= 0) {
        return CONSTANTS[value.intValue()]!!
      }
      return Gas(value)
    }

    /**
     * Return a [Gas] containing the specified value.
     * @throws IllegalArgumentException If the value is negative.
     */
    @JvmStatic
    fun valueOf(value: Long): Gas {
      require(value >= 0) { "Argument must be positive" }
      if (value <= MAX_CONSTANT) {
        return CONSTANTS[value.toInt()]!!
      }
      return Gas(value)
    }

    /**
     * Return a [Gas] containing the specified value.
     * @throws IllegalArgumentException If the value is negative.
     */
    @JvmStatic
    fun valueOf(value: BigInteger): Gas {
      require(value.signum() >= 0) { "Argument must be positive" }
      if (value.compareTo(BI_MAX_CONSTANT) <= 0) {
        return CONSTANTS[value.toInt()]!!
      }
      return Gas(UInt256.valueOf(value))
    }

    /** Provides the minimum value between 2 gas objects. */
    @JvmStatic
    fun minimum(one: Gas, two: Gas): Gas = if (one.compareTo(two) <= 0) one else two
  }

  /** The price of this amount of gas given the provided price per unit of gas. */
  fun priceFor(gasPrice: Wei): Wei = Wei.valueOf(gasPrice.toUInt256().multiply(this.toUInt256()))

  /** Returns true if the gas value is past the maximum allowed gas, 2^63 -1 */
  fun tooHigh(): Boolean = this.greaterThan(MAX)
}
