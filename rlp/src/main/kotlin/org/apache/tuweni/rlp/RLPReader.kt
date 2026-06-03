// Copyright The Tuweni Authors
// SPDX-License-Identifier: Apache-2.0
package org.apache.tuweni.rlp

import org.apache.tuweni.bytes.Bytes
import org.apache.tuweni.units.bigints.UInt256
import java.math.BigInteger
import java.nio.charset.StandardCharsets
import java.util.function.BiConsumer
import java.util.function.Function

/** A reader for consuming values from an RLP encoded source. */
interface RLPReader {

  /**
   * Determine if this reader is lenient by default.
   *
   * A non-lenient reader will throw [InvalidRLPEncodingException] from any read method if the
   * source RLP has not used a minimal encoding format for the value.
   *
   * @return `true` if the reader is lenient, and `false` otherwise (default).
   */
  fun isLenient(): Boolean

  /**
   * Read the next value from the RLP source.
   *
   * @return The bytes for the next value.
   * @throws InvalidRLPEncodingException If there is an error decoding the RLP source.
   * @throws EndOfRLPException If there are no more RLP values to read.
   */
  fun readValue(): Bytes = readValue(isLenient())

  /**
   * Read the next value from the RLP source.
   *
   * @param lenient If `false`, an exception will be thrown if the value is not minimally encoded.
   * @return The bytes for the next value.
   * @throws InvalidRLPEncodingException If there is an error decoding the RLP source.
   * @throws EndOfRLPException If there are no more RLP values to read.
   */
  fun readValue(lenient: Boolean): Bytes

  /**
   * Read a byte array from the RLP source.
   *
   * @return The byte array for the next value.
   * @throws InvalidRLPEncodingException If there is an error decoding the RLP source.
   * @throws EndOfRLPException If there are no more RLP values to read.
   */
  fun readByteArray(): ByteArray = readValue().toArrayUnsafe()

  /**
   * Read a byte from the RLP source.
   *
   * @return The byte for the next value.
   * @throws InvalidRLPEncodingException If there is an error decoding the RLP source.
   * @throws EndOfRLPException If there are no more RLP values to read.
   */
  fun readByte(): Byte = readByte(isLenient())

  /**
   * Read a byte from the RLP source.
   *
   * @param lenient If `false`, an exception will be thrown if the byte is not minimally encoded.
   * @return The byte for the next value.
   * @throws InvalidRLPEncodingException If there is an error decoding the RLP source.
   * @throws EndOfRLPException If there are no more RLP values to read.
   */
  fun readByte(lenient: Boolean): Byte {
    val bytes = readValue(lenient)
    if (bytes.size() != 1) {
      throw InvalidRLPTypeException("Value is not a single byte")
    }
    return bytes.get(0)
  }

  /**
   * Read an integer value from the RLP source.
   *
   * @return An integer.
   * @throws InvalidRLPEncodingException If there is an error decoding the RLP source.
   * @throws InvalidRLPTypeException If the next RLP value cannot be represented as an integer.
   * @throws EndOfRLPException If there are no more RLP values to read.
   */
  fun readInt(): Int = readInt(isLenient())

  /**
   * Read an integer value from the RLP source.
   *
   * @param lenient If `false`, an exception will be thrown if the integer is not minimally encoded.
   * @return An integer.
   * @throws InvalidRLPEncodingException If there is an error decoding the RLP source, or the
   *   integer is not minimally encoded and `lenient` is `false`.
   * @throws InvalidRLPTypeException If the next RLP value cannot be represented as an integer.
   * @throws EndOfRLPException If there are no more RLP values to read.
   */
  fun readInt(lenient: Boolean): Int {
    val bytes = readValue()
    if (!lenient && bytes.hasLeadingZeroByte()) {
      throw InvalidRLPEncodingException("Integer value was not minimally encoded")
    }
    try {
      return bytes.toInt()
    } catch (e: IllegalArgumentException) {
      throw InvalidRLPTypeException("Value is too large to be represented as an int")
    }
  }

  /**
   * Read a long value from the RLP source.
   *
   * @return A long.
   * @throws InvalidRLPEncodingException If there is an error decoding the RLP source.
   * @throws InvalidRLPTypeException If the next RLP value cannot be represented as a long.
   * @throws EndOfRLPException If there are no more RLP values to read.
   */
  fun readLong(): Long = readLong(isLenient())

  /**
   * Read a long value from the RLP source.
   *
   * @param lenient If `false`, an exception will be thrown if the integer is not minimally encoded.
   * @return A long.
   * @throws InvalidRLPEncodingException If there is an error decoding the RLP source, or the
   *   integer is not minimally encoded and `lenient` is `false`.
   * @throws InvalidRLPTypeException If the next RLP value cannot be represented as a long.
   * @throws EndOfRLPException If there are no more RLP values to read.
   */
  fun readLong(lenient: Boolean): Long {
    val bytes = readValue()
    if (!lenient && bytes.hasLeadingZeroByte()) {
      throw InvalidRLPEncodingException("Integer value was not minimally encoded")
    }
    try {
      return bytes.toLong()
    } catch (e: IllegalArgumentException) {
      throw InvalidRLPTypeException("Value is too large to be represented as a long")
    }
  }

  /**
   * Read a [UInt256] value from the RLP source.
   *
   * @return A [UInt256] value.
   * @throws InvalidRLPEncodingException If there is an error decoding the RLP source.
   * @throws InvalidRLPTypeException If the next RLP value cannot be represented as a long.
   * @throws EndOfRLPException If there are no more RLP values to read.
   */
  fun readUInt256(): UInt256 = readUInt256(isLenient())

  /**
   * Read a [UInt256] value from the RLP source.
   *
   * @param lenient If `false`, an exception will be thrown if the integer is not minimally encoded.
   * @return A [UInt256] value.
   * @throws InvalidRLPEncodingException If there is an error decoding the RLP source, or the
   *   integer is not minimally encoded and `lenient` is `false`.
   * @throws InvalidRLPTypeException If the next RLP value cannot be represented as a long.
   * @throws EndOfRLPException If there are no more RLP values to read.
   */
  fun readUInt256(lenient: Boolean): UInt256 {
    val bytes = readValue()
    if (!lenient && bytes.hasLeadingZeroByte()) {
      throw InvalidRLPEncodingException("Integer value was not minimally encoded")
    }
    try {
      return UInt256.fromBytes(bytes)
    } catch (e: IllegalArgumentException) {
      throw InvalidRLPTypeException("Value is too large to be represented as a UInt256")
    }
  }

  /**
   * Read a big integer value from the RLP source.
   *
   * @return A big integer.
   * @throws InvalidRLPEncodingException If there is an error decoding the RLP source.
   * @throws InvalidRLPTypeException If the next RLP value cannot be represented as a big integer.
   * @throws EndOfRLPException If there are no more RLP values to read.
   */
  fun readBigInteger(): BigInteger = readBigInteger(isLenient())

  /**
   * Read a big integer value from the RLP source.
   *
   * @param lenient If `false`, an exception will be thrown if the integer is not minimally encoded.
   * @return A big integer.
   * @throws InvalidRLPEncodingException If there is an error decoding the RLP source, or the
   *   integer is not minimally encoded and `lenient` is `false`.
   * @throws InvalidRLPTypeException If the next RLP value cannot be represented as a big integer.
   * @throws EndOfRLPException If there are no more RLP values to read.
   */
  fun readBigInteger(lenient: Boolean): BigInteger {
    val bytes = readValue()
    if (!lenient && bytes.hasLeadingZeroByte()) {
      throw InvalidRLPEncodingException("Integer value was not minimally encoded")
    }
    return bytes.toUnsignedBigInteger()
  }

  /**
   * Read a string value from the RLP source.
   *
   * @return A string.
   * @throws InvalidRLPEncodingException If there is an error decoding the RLP source.
   * @throws InvalidRLPTypeException If the next RLP value cannot be represented as a string.
   * @throws EndOfRLPException If there are no more RLP values to read.
   */
  fun readString(): String = readString(isLenient())

  /**
   * Read a string value from the RLP source.
   *
   * @param lenient If `false`, an exception will be thrown if the integer is not minimally encoded.
   * @return A string.
   * @throws InvalidRLPEncodingException If there is an error decoding the RLP source.
   * @throws InvalidRLPTypeException If the next RLP value cannot be represented as a string.
   * @throws EndOfRLPException If there are no more RLP values to read.
   */
  fun readString(lenient: Boolean): String =
    String(readValue(lenient).toArrayUnsafe(), StandardCharsets.UTF_8)

  /**
   * Check if the next item to be read is a list.
   *
   * @return `true` if the next item to be read is a list.
   * @throws EndOfRLPException If there are no more RLP values to read.
   */
  fun nextIsList(): Boolean

  /**
   * Check if the next item to be read is empty.
   *
   * @return `true` if the next item to be read is empty.
   * @throws EndOfRLPException If there are no more RLP values to read.
   */
  fun nextIsEmpty(): Boolean

  /**
   * Read a list of values from the RLP source.
   *
   * @param fn A function that will be provided a [RLPReader].
   * @param T The result type of the reading function.
   * @return The result from the reading function.
   * @throws InvalidRLPEncodingException If there is an error decoding the RLP source.
   * @throws InvalidRLPTypeException If the next RLP value is not a list.
   * @throws EndOfRLPException If there are no more RLP values to read.
   */
  fun <T> readList(fn: Function<RLPReader, T>): T = readList(isLenient(), fn)

  /**
   * Read a list of values from the RLP source.
   *
   * @param lenient If `false`, an exception will be thrown if the integer is not minimally encoded.
   * @param fn A function that will be provided a [RLPReader].
   * @param T The result type of the reading function.
   * @return The result from the reading function.
   * @throws InvalidRLPEncodingException If there is an error decoding the RLP source.
   * @throws InvalidRLPTypeException If the next RLP value is not a list.
   * @throws EndOfRLPException If there are no more RLP values to read.
   */
  fun <T> readList(lenient: Boolean, fn: Function<RLPReader, T>): T

  /**
   * Read a list of values from the RLP source, populating a mutable output list.
   *
   * @param fn A function that will be provided with a [RLPReader] and a mutable output list.
   * @return The list supplied to `fn`.
   * @throws InvalidRLPEncodingException If there is an error decoding the RLP source.
   * @throws InvalidRLPTypeException If the next RLP value is not a list.
   * @throws EndOfRLPException If there are no more RLP values to read.
   */
  fun readList(fn: BiConsumer<RLPReader, MutableList<Any>>): MutableList<Any> =
    readList(isLenient(), fn)

  /**
   * Read a list of values from the RLP source, populating a list using a function interpreting each
   * value.
   *
   * @param fn A function creating a new element of the list for each value in the RLP list.
   * @param T The type of the list elements.
   * @return The list supplied to `fn`.
   * @throws InvalidRLPEncodingException If there is an error decoding the RLP source.
   * @throws InvalidRLPTypeException If the next RLP value is not a list.
   * @throws EndOfRLPException If there are no more RLP values to read.
   */
  fun <T> readListContents(fn: Function<RLPReader, T>): MutableList<T> =
    readListContents(isLenient(), fn)

  /**
   * Read a list of values from the RLP source, populating a mutable output list.
   *
   * @param lenient If `false`, an exception will be thrown if the integer is not minimally encoded.
   * @param fn A function that will be provided with a [RLPReader] and a mutable output list.
   * @return The list supplied to `fn`.
   * @throws InvalidRLPEncodingException If there is an error decoding the RLP source.
   * @throws InvalidRLPTypeException If the next RLP value is not a list.
   * @throws EndOfRLPException If there are no more RLP values to read.
   */
  fun readList(
    lenient: Boolean,
    fn: BiConsumer<RLPReader, MutableList<Any>>,
  ): MutableList<Any> =
    readList(
      lenient,
      Function { reader ->
        val list: MutableList<Any> = ArrayList()
        fn.accept(reader, list)
        list
      },
    )

  /**
   * Read a list of values from the RLP source, populating a list using a function interpreting each
   * value.
   *
   * @param lenient If `false`, an exception will be thrown if the integer is not minimally encoded.
   * @param fn A function creating a new element of the list for each value in the RLP list.
   * @param T The type of the list elements.
   * @return The list supplied to `fn`.
   * @throws InvalidRLPEncodingException If there is an error decoding the RLP source.
   * @throws InvalidRLPTypeException If the next RLP value is not a list.
   * @throws EndOfRLPException If there are no more RLP values to read.
   */
  fun <T> readListContents(
    lenient: Boolean,
    fn: Function<RLPReader, T>,
  ): MutableList<T> =
    readList(
      lenient,
      Function { reader ->
        val list: MutableList<T> = ArrayList()
        while (!reader.isComplete()) {
          list.add(fn.apply(reader))
        }
        list
      },
    )

  /**
   * Skip the next value or list in the RLP source.
   *
   * @throws InvalidRLPEncodingException If there is an error decoding the RLP source.
   * @throws EndOfRLPException If there are no more RLP values to read.
   */
  fun skipNext() {
    skipNext(isLenient())
  }

  /**
   * Skip the next value or list in the RLP source.
   *
   * @param lenient If `false`, an exception will be thrown if the integer is not minimally encoded.
   * @throws InvalidRLPEncodingException If there is an error decoding the RLP source.
   * @throws EndOfRLPException If there are no more RLP values to read.
   */
  fun skipNext(lenient: Boolean)

  /**
   * The number of remaining values to read.
   *
   * @return The number of remaining values to read.
   */
  fun remaining(): Int

  /**
   * Check if all values have been read.
   *
   * @return `true` if all values have been read.
   */
  fun isComplete(): Boolean

  /**
   * Returns reader's index
   *
   * @return current reader position
   */
  fun position(): Int

  /**
   * Provides the remainder of the bytes that have not been read yet.
   *
   * @return the remainder of the input at current position
   */
  fun readRemaining(): Bytes
}
