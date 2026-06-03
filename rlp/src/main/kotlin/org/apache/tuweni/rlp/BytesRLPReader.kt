// Copyright The Tuweni Authors
// SPDX-License-Identifier: Apache-2.0
package org.apache.tuweni.rlp

import org.apache.tuweni.bytes.Bytes
import java.util.function.Function

internal class BytesRLPReader(
  private val content: Bytes,
  private val lenient: Boolean,
) : RLPReader {

  private var index: Int = 0

  override fun isLenient(): Boolean = lenient

  override fun readRemaining(): Bytes {
    val remaining = content.size() - index
    if (remaining == 0) {
      return Bytes.EMPTY
    }
    return content.slice(index++, remaining)
  }

  override fun readValue(lenient: Boolean): Bytes {
    var remaining = content.size() - index
    if (remaining == 0) {
      throw EndOfRLPException()
    }
    val prefix = content.get(index).toInt() and 0xFF
    if (prefix <= 0x7f) {
      return content.slice(index++, 1)
    }
    remaining--

    if (prefix <= 0xb7) {
      val length = prefix - 0x80
      if (remaining < length) {
        throw InvalidRLPEncodingException(
          "Insufficient bytes in RLP encoding: expected $length but have only $remaining",
        )
      }
      val bytes = content.slice(index + 1, length)
      if (!lenient && length == 1 && (bytes.get(0).toInt() and 0xFF) <= 0x7f) {
        throw InvalidRLPEncodingException(
          "Value should have been encoded as a single byte " + bytes.toHexString(),
        )
      }
      index += 1 + length
      return bytes
    }
    if (prefix <= 0xbf) {
      val lengthOfLength = prefix - 0xb7
      if (remaining < lengthOfLength) {
        throw InvalidRLPEncodingException(
          "Insufficient bytes in RLP encoding: expected $lengthOfLength but have only $remaining",
        )
      }

      remaining -= lengthOfLength
      val length = getLength(lengthOfLength, lenient, "value")

      if (remaining < length) {
        throw InvalidRLPEncodingException(
          "Insufficient bytes in RLP encoding: expected $length but have only $remaining",
        )
      }

      index += 1 + lengthOfLength
      val bytes = content.slice(index, length)
      index += length
      return bytes
    }
    throw InvalidRLPTypeException("Attempted to read a value but next item is a list")
  }

  override fun nextIsList(): Boolean {
    val remaining = content.size() - index
    if (remaining == 0) {
      throw EndOfRLPException()
    }
    val prefix = content.get(index).toInt() and 0xFF
    return prefix > 0xbf
  }

  override fun nextIsEmpty(): Boolean {
    val remaining = content.size() - index
    if (remaining == 0) {
      throw EndOfRLPException()
    }
    val prefix = content.get(index).toInt() and 0xFF
    return prefix == 0x80
  }

  override fun <T> readList(lenient: Boolean, fn: Function<RLPReader, T>): T {
    return fn.apply(BytesRLPReader(readListBytes(lenient), lenient))
  }

  override fun skipNext(lenient: Boolean) {
    var remaining = content.size() - index
    if (remaining == 0) {
      throw EndOfRLPException()
    }
    val prefix = content.get(index).toInt() and 0xFF
    if (prefix <= 0x7f) {
      index++
      return
    }
    remaining--

    if (prefix <= 0xb7) {
      val length = prefix - 0x80
      if (remaining < length) {
        throw InvalidRLPEncodingException(
          "Insufficient bytes in RLP encoding: expected $length but have only $remaining",
        )
      }
      if (!lenient && length == 1 && (content.get(index + 1).toInt() and 0xFF) <= 0x7f) {
        throw InvalidRLPEncodingException(
          "Value should have been encoded as a single byte " +
            content.slice(index + 1, 1).toHexString(),
        )
      }
      index += 1 + length
      return
    }
    if (prefix <= 0xbf) {
      val lengthOfLength = prefix - 0xb7
      if (remaining < lengthOfLength) {
        throw InvalidRLPEncodingException(
          "Insufficient bytes in RLP encoding: expected $lengthOfLength but have only $remaining",
        )
      }

      remaining -= lengthOfLength
      val length = getLength(lengthOfLength, lenient, "value")

      if (remaining < length) {
        throw InvalidRLPEncodingException(
          "Insufficient bytes in RLP encoding: expected $length but have only $remaining",
        )
      }

      index += 1 + lengthOfLength + length
      return
    }
    if (prefix <= 0xf7) {
      val length = prefix - 0xc0
      if (remaining < length) {
        throw InvalidRLPEncodingException(
          "Insufficient bytes in RLP encoding: expected $length but have only $remaining",
        )
      }
      index += 1 + length
      return
    }

    val lengthOfLength = prefix - 0xf7
    if (remaining < lengthOfLength) {
      throw InvalidRLPEncodingException(
        "Insufficient bytes in RLP encoding: expected $lengthOfLength but have only $remaining",
      )
    }

    remaining -= lengthOfLength
    val length = getLength(lengthOfLength, lenient, "list")

    if (remaining < length) {
      throw InvalidRLPEncodingException(
        "Insufficient bytes in RLP encoding: expected $lengthOfLength but have only $remaining",
      )
    }

    index += 1 + lengthOfLength + length
  }

  override fun remaining(): Int {
    val oldIndex = index
    try {
      var count = 0
      while (!isComplete()) {
        count++
        skipNext()
      }
      return count
    } finally {
      index = oldIndex
    }
  }

  override fun isComplete(): Boolean = (content.size() - index) == 0

  override fun position(): Int = index

  private fun readListBytes(lenient: Boolean): Bytes {
    var remaining = content.size() - index
    if (remaining == 0) {
      throw EndOfRLPException()
    }
    val prefix = content.get(index).toInt() and 0xFF
    if (prefix <= 0xbf) {
      throw InvalidRLPTypeException("Attempted to read a list but next item is a value")
    }
    remaining--

    if (prefix <= 0xf7) {
      val length = prefix - 0xc0
      if (remaining < length) {
        throw InvalidRLPEncodingException(
          "Insufficient bytes in RLP encoding: expected $length but have only $remaining",
        )
      }
      index++
      val bytes = content.slice(index, length)
      index += length
      return bytes
    }

    val lengthOfLength = prefix - 0xf7
    if (remaining < lengthOfLength) {
      throw InvalidRLPEncodingException(
        "Insufficient bytes in RLP encoding: expected $lengthOfLength but have only $remaining",
      )
    }

    remaining -= lengthOfLength
    val length = getLength(lengthOfLength, lenient, "list")

    if (remaining < length) {
      throw InvalidRLPEncodingException(
        "Insufficient bytes in RLP encoding: expected $length but have only $remaining",
      )
    }

    index += 1 + lengthOfLength
    val bytes = content.slice(index, length)
    index += length
    return bytes
  }

  private fun getLength(lengthOfLength: Int, lenient: Boolean, type: String): Int {
    var lengthBytes = content.slice(index + 1, lengthOfLength)
    if (!lenient) {
      if (lengthBytes.hasLeadingZeroByte()) {
        throw InvalidRLPEncodingException("RLP $type length contains leading zero bytes")
      }
    } else {
      lengthBytes = lengthBytes.trimLeadingZeros()
    }
    if (lengthBytes.size() == 0) {
      throw InvalidRLPEncodingException("RLP $type length is zero")
    }
    // Check if the length is greater than a 4 byte integer
    if (lengthBytes.size() > 4) {
      throw InvalidRLPEncodingException("RLP $type length is oversized")
    }
    val length = lengthBytes.toInt()
    if (length < 0) {
      // Java ints are two's compliment, so this was oversized
      throw InvalidRLPEncodingException("RLP $type length is oversized")
    }
    assert(length > 0)
    if (!lenient && length <= 55) {
      throw InvalidRLPEncodingException(
        "RLP $type length of $length was not minimally encoded",
      )
    }
    return length
  }
}
