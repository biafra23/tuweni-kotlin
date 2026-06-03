// Copyright The Tuweni Authors
// SPDX-License-Identifier: Apache-2.0
package org.apache.tuweni.io

import java.util.Arrays

internal object Base58Codec {

  private val ENCODE_TABLE =
    byteArrayOf(
      '1'.code.toByte(), '2'.code.toByte(), '3'.code.toByte(), '4'.code.toByte(),
      '5'.code.toByte(), '6'.code.toByte(), '7'.code.toByte(), '8'.code.toByte(),
      '9'.code.toByte(), 'A'.code.toByte(), 'B'.code.toByte(), 'C'.code.toByte(),
      'D'.code.toByte(), 'E'.code.toByte(), 'F'.code.toByte(), 'G'.code.toByte(),
      'H'.code.toByte(), 'J'.code.toByte(), 'K'.code.toByte(), 'L'.code.toByte(),
      'M'.code.toByte(), 'N'.code.toByte(), 'P'.code.toByte(), 'Q'.code.toByte(),
      'R'.code.toByte(), 'S'.code.toByte(), 'T'.code.toByte(), 'U'.code.toByte(),
      'V'.code.toByte(), 'W'.code.toByte(), 'X'.code.toByte(), 'Y'.code.toByte(),
      'Z'.code.toByte(), 'a'.code.toByte(), 'b'.code.toByte(), 'c'.code.toByte(),
      'd'.code.toByte(), 'e'.code.toByte(), 'f'.code.toByte(), 'g'.code.toByte(),
      'h'.code.toByte(), 'i'.code.toByte(), 'j'.code.toByte(), 'k'.code.toByte(),
      'm'.code.toByte(), 'n'.code.toByte(), 'o'.code.toByte(), 'p'.code.toByte(),
      'q'.code.toByte(), 'r'.code.toByte(), 's'.code.toByte(), 't'.code.toByte(),
      'u'.code.toByte(), 'v'.code.toByte(), 'w'.code.toByte(), 'x'.code.toByte(),
      'y'.code.toByte(), 'z'.code.toByte(),
    )

  private val DECODE_TABLE =
    byteArrayOf(
      // 00-0f
      -1, -1, -1, -1, -1, -1, -1, -1, -1, -1, -1, -1, -1, -1, -1, -1,
      // 10-1f
      -1, -1, -1, -1, -1, -1, -1, -1, -1, -1, -1, -1, -1, -1, -1, -1,
      // 20-2f + - /
      -1, -1, -1, -1, -1, -1, -1, -1, -1, -1, -1, -1, -1, -1, -1, -1,
      // 30-3f 0-9
      -1, 0, 1, 2, 3, 4, 5, 6, 7, 8, -1, -1, -1, -1, -1, -1,
      // 40-4f A-O
      -1, 9, 10, 11, 12, 13, 14, 15, 16, -1, 17, 18, 19, 20, 21, -1,
      // 50-5f P-Z _
      22, 23, 24, 25, 26, 27, 28, 29, 30, 31, 32, -1, -1, -1, -1, -1,
      // 60-6f a-o
      -1, 33, 34, 35, 36, 37, 38, 39, 40, 41, 42, 43, -1, 44, 45, 46,
      // 70-7a p-z
      47, 48, 49, 50, 51, 52, 53, 54, 55, 56, 57,
    )

  fun encode(decoded: ByteArray): ByteArray {
    val input = decoded.copyOf(decoded.size)
    val encoded = ByteArray(input.size * 2)
    var inputStart = 0
    var outputStart = encoded.size
    var zeros = 0

    while (inputStart < input.size) {
      if (input[inputStart].toInt() == 0 && outputStart == encoded.size) {
        zeros++
        inputStart++
        continue
      }
      var remainder = 0
      for (i in input.indices) {
        val digit = input[i].toInt() and 0xFF
        val temp = remainder * 256 + digit
        input[i] = (temp / 58).toByte()
        remainder = temp % 58
      }
      encoded[--outputStart] = ENCODE_TABLE[remainder]
      if (input[inputStart].toInt() == 0) {
        inputStart++
      }
    }
    Arrays.fill(encoded, outputStart - zeros, outputStart, ENCODE_TABLE[0])
    return Arrays.copyOfRange(encoded, outputStart - zeros, encoded.size)
  }

  fun decode(encoded: String): ByteArray {
    val input = ByteArray(encoded.length)
    val decoded = ByteArray(input.size)
    for (i in input.indices) {
      input[i] = DECODE_TABLE[encoded[i].code]
      if (input[i].toInt() == -1) {
        throw IllegalArgumentException("Invalid character " + encoded[i])
      }
    }
    var inputStart = 0
    var outputStart = input.size
    var zeros = 0

    while (inputStart < input.size) {
      if (input[inputStart].toInt() == 0 && outputStart == input.size) {
        zeros++
        inputStart++
        continue
      }
      var remainder = 0
      for (i in input.indices) {
        val digit = input[i].toInt() and 0xFF
        val temp = remainder * 58 + digit
        input[i] = (temp / 256).toByte()
        remainder = temp % 256
      }
      decoded[--outputStart] = remainder.toByte()
      if (input[inputStart].toInt() == 0) {
        inputStart++
      }
    }
    Arrays.fill(decoded, outputStart - zeros, outputStart, 0.toByte())
    return Arrays.copyOfRange(decoded, outputStart - zeros, decoded.size)
  }
}
