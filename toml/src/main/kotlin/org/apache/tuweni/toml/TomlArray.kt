// Copyright The Tuweni Authors
// SPDX-License-Identifier: Apache-2.0
package org.apache.tuweni.toml

import java.io.IOException
import java.io.UncheckedIOException
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.OffsetDateTime

/** An array of TOML values. */
interface TomlArray {

  /**
   * Provides the size of the array.
   *
   * @return The size of the array.
   */
  fun size(): Int

  /**
   * Returns true if the array is empty.
   *
   * @return `true` if the array is empty.
   */
  fun isEmpty(): Boolean

  /**
   * Returns true if the array contains strings.
   *
   * @return `true` if the array contains strings.
   */
  fun containsStrings(): Boolean

  /**
   * Returns true if the array contains longs.
   *
   * @return `true` if the array contains longs.
   */
  fun containsLongs(): Boolean

  /**
   * Returns true if the array contains doubles.
   *
   * @return `true` if the array contains doubles.
   */
  fun containsDoubles(): Boolean

  /**
   * Returns true if the array contains booleans.
   *
   * @return `true` if the array contains booleans.
   */
  fun containsBooleans(): Boolean

  /**
   * Returns true if the array contains offset date times.
   *
   * @return `true` if the array contains [OffsetDateTime]s.
   */
  fun containsOffsetDateTimes(): Boolean

  /**
   * Returns true if the array contains local date times.
   *
   * @return `true` if the array contains [LocalDateTime]s.
   */
  fun containsLocalDateTimes(): Boolean

  /**
   * Returns true if the array contains local dates.
   *
   * @return `true` if the array contains [LocalDate]s.
   */
  fun containsLocalDates(): Boolean

  /**
   * Returns true if the array contains local time objects.
   *
   * @return `true` if the array contains [LocalTime]s.
   */
  fun containsLocalTimes(): Boolean

  /**
   * Returns true if the array contains arrays.
   *
   * @return `true` if the array contains arrays.
   */
  fun containsArrays(): Boolean

  /**
   * Returns true if the array contains tables.
   *
   * @return `true` if the array contains tables.
   */
  fun containsTables(): Boolean

  /**
   * Get a value at a specified index.
   *
   * @param index The array index.
   * @return The value.
   * @throws IndexOutOfBoundsException If the index is out of bounds.
   */
  fun get(index: Int): Any

  /**
   * Get the position where a value is defined in the TOML document.
   *
   * @param index The array index.
   * @return The input position.
   * @throws IndexOutOfBoundsException If the index is out of bounds.
   */
  fun inputPositionOf(index: Int): TomlPosition

  /**
   * Get a string at a specified index.
   *
   * @param index The array index.
   * @return The value.
   * @throws IndexOutOfBoundsException If the index is out of bounds.
   * @throws TomlInvalidTypeException If the value is not a long.
   */
  fun getString(index: Int): String {
    val value = get(index)
    if (value !is String) {
      throw TomlInvalidTypeException("key at index $index is a ${TomlType.typeNameFor(value)}")
    }
    return value
  }

  /**
   * Get a long at a specified index.
   *
   * @param index The array index.
   * @return The value.
   * @throws IndexOutOfBoundsException If the index is out of bounds.
   * @throws TomlInvalidTypeException If the value is not a long.
   */
  fun getLong(index: Int): Long {
    val value = get(index)
    if (value !is Long) {
      throw TomlInvalidTypeException("key at index $index is a ${TomlType.typeNameFor(value)}")
    }
    return value
  }

  /**
   * Get a double at a specified index.
   *
   * @param index The array index.
   * @return The value.
   * @throws IndexOutOfBoundsException If the index is out of bounds.
   * @throws TomlInvalidTypeException If the value is not a long.
   */
  fun getDouble(index: Int): Double {
    val value = get(index)
    if (value !is Double) {
      throw TomlInvalidTypeException("key at index $index is a ${TomlType.typeNameFor(value)}")
    }
    return value
  }

  /**
   * Get a boolean at a specified index.
   *
   * @param index The array index.
   * @return The value.
   * @throws IndexOutOfBoundsException If the index is out of bounds.
   * @throws TomlInvalidTypeException If the value is not a long.
   */
  fun getBoolean(index: Int): Boolean {
    val value = get(index)
    if (value !is Boolean) {
      throw TomlInvalidTypeException("key at index $index is a ${TomlType.typeNameFor(value)}")
    }
    return value
  }

  /**
   * Get an offset date time at a specified index.
   *
   * @param index The array index.
   * @return The value.
   * @throws IndexOutOfBoundsException If the index is out of bounds.
   * @throws TomlInvalidTypeException If the value is not an [OffsetDateTime].
   */
  fun getOffsetDateTime(index: Int): OffsetDateTime {
    val value = get(index)
    if (value !is OffsetDateTime) {
      throw TomlInvalidTypeException("key at index $index is a ${TomlType.typeNameFor(value)}")
    }
    return value
  }

  /**
   * Get a local date time at a specified index.
   *
   * @param index The array index.
   * @return The value.
   * @throws IndexOutOfBoundsException If the index is out of bounds.
   * @throws TomlInvalidTypeException If the value is not a [LocalDateTime].
   */
  fun getLocalDateTime(index: Int): LocalDateTime {
    val value = get(index)
    if (value !is LocalDateTime) {
      throw TomlInvalidTypeException("key at index $index is a ${TomlType.typeNameFor(value)}")
    }
    return value
  }

  /**
   * Get a local date at a specified index.
   *
   * @param index The array index.
   * @return The value.
   * @throws IndexOutOfBoundsException If the index is out of bounds.
   * @throws TomlInvalidTypeException If the value is not a [LocalDate].
   */
  fun getLocalDate(index: Int): LocalDate {
    val value = get(index)
    if (value !is LocalDate) {
      throw TomlInvalidTypeException("key at index $index is a ${TomlType.typeNameFor(value)}")
    }
    return value
  }

  /**
   * Get a local time at a specified index.
   *
   * @param index The array index.
   * @return The value.
   * @throws IndexOutOfBoundsException If the index is out of bounds.
   * @throws TomlInvalidTypeException If the value is not a [LocalTime].
   */
  fun getLocalTime(index: Int): LocalTime {
    val value = get(index)
    if (value !is LocalTime) {
      throw TomlInvalidTypeException("key at index $index is a ${TomlType.typeNameFor(value)}")
    }
    return value
  }

  /**
   * Get an array at a specified index.
   *
   * @param index The array index.
   * @return The value.
   * @throws IndexOutOfBoundsException If the index is out of bounds.
   * @throws TomlInvalidTypeException If the value is not an array.
   */
  fun getArray(index: Int): TomlArray {
    val value = get(index)
    if (value !is TomlArray) {
      throw TomlInvalidTypeException("key at index $index is a ${TomlType.typeNameFor(value)}")
    }
    return value
  }

  /**
   * Get a table at a specified index.
   *
   * @param index The array index.
   * @return The value.
   * @throws IndexOutOfBoundsException If the index is out of bounds.
   * @throws TomlInvalidTypeException If the value is not a table.
   */
  fun getTable(index: Int): TomlTable {
    val value = get(index)
    if (value !is TomlTable) {
      throw TomlInvalidTypeException("key at index $index is a ${TomlType.typeNameFor(value)}")
    }
    return value
  }

  /**
   * Get the elements of this array as a [List].
   *
   * Note that this does not do a deep conversion. If this array contains tables or arrays, they
   * will be of type [TomlTable] or [TomlArray] respectively.
   *
   * @return The elements of this array as a [List].
   */
  fun toList(): List<Any>

  /**
   * Return a representation of this array using JSON.
   *
   * @return A JSON representation of this array.
   */
  fun toJson(): String {
    val builder = StringBuilder()
    try {
      toJson(builder)
    } catch (e: IOException) {
      // not reachable
      throw UncheckedIOException(e)
    }
    return builder.toString()
  }

  /**
   * Append a JSON representation of this array to the appendable output.
   *
   * @param appendable The appendable output.
   * @throws IOException If an IO error occurs.
   */
  @Throws(IOException::class)
  fun toJson(appendable: Appendable) {
    JsonSerializer.toJson(this, appendable)
  }
}
