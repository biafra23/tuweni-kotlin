// Copyright The Tuweni Authors
// SPDX-License-Identifier: Apache-2.0
package org.apache.tuweni.bytes

internal object BytesValues {
  const val MAX_UNSIGNED_SHORT: Int = (1 shl 16) - 1
  const val MAX_UNSIGNED_INT: Long = (1L shl 32) - 1
  const val MAX_UNSIGNED_LONG: Long = Long.MAX_VALUE

  fun fromHexString(str: CharSequence, destSize: Int, lenient: Boolean): Bytes =
    Bytes.wrap(fromRawHexString(str, destSize, lenient))

  fun fromRawHexString(str: CharSequence, destSize: Int, lenient: Boolean): ByteArray {
    var len = str.length
    var hex: CharSequence = str
    if (len >= 2 && str[0] == '0' && str[1] == 'x') {
      hex = str.subSequence(2, len)
      len -= 2
    }

    var idxShift = 0
    if ((len and 0x01) != 0) {
      if (!lenient) {
        throw IllegalArgumentException("Invalid odd-length hex binary representation")
      }
      hex = "0$hex"
      len += 1
      idxShift = 1
    }

    val size = len shr 1
    var actualDestSize = destSize
    if (actualDestSize < 0) {
      actualDestSize = size
    } else {
      Checks.checkArgument(
        size <= actualDestSize,
        "Hex value is too large: expected at most %s bytes but got %s",
        actualDestSize,
        size,
      )
    }

    val out = ByteArray(actualDestSize)

    val destOffset = actualDestSize - size
    var i = destOffset
    var j = 0
    while (j < len) {
      val h = Character.digit(hex[j], 16)
      if (h == -1) {
        throw IllegalArgumentException(
          String.format(
            "Illegal character '%c' found at index %d in hex binary representation",
            hex[j],
            j - idxShift,
          ),
        )
      }
      j++
      val l = Character.digit(hex[j], 16)
      if (l == -1) {
        throw IllegalArgumentException(
          String.format(
            "Illegal character '%c' found at index %d in hex binary representation",
            hex[j],
            j - idxShift,
          ),
        )
      }
      j++
      out[i] = ((h shl 4) + l).toByte()
      i++
    }
    return out
  }
}
