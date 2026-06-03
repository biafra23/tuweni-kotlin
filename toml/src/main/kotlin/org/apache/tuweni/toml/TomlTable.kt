// Copyright The Tuweni Authors
// SPDX-License-Identifier: Apache-2.0
package org.apache.tuweni.toml

import org.apache.tuweni.toml.Toml.joinKeyPath
import java.io.IOException
import java.io.UncheckedIOException
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.OffsetDateTime
import java.util.function.BooleanSupplier
import java.util.function.DoubleSupplier
import java.util.function.LongSupplier
import java.util.function.Supplier
import java.util.stream.Collectors

/** An interface for accessing data stored in Tom's Obvious, Minimal Language (TOML). */
interface TomlTable {

  /**
   * Provides the size of the table
   *
   * @return The number of entries in this table.
   */
  fun size(): Int

  /**
   * Returns true if there are no entries in this table
   *
   * @return `true` if there are no entries in this table.
   */
  fun isEmpty(): Boolean

  /**
   * Check if a key was set in the TOML document.
   *
   * @param dottedKey A dotted key (e.g. `"server.port"`).
   * @return `true` if the key was set in the TOML document.
   * @throws IllegalArgumentException If the key cannot be parsed.
   */
  fun contains(dottedKey: String): Boolean = contains(Parser.parseDottedKey(dottedKey))

  /**
   * Check if a key was set in the TOML document.
   *
   * @param path The key path.
   * @return `true` if the key was set in the TOML document.
   */
  fun contains(path: List<String>): Boolean {
    return try {
      get(path) != null
    } catch (e: TomlInvalidTypeException) {
      false
    }
  }

  /**
   * Get the keys of this table.
   *
   * The returned set contains only immediate keys to this table, and not dotted keys or key
   * paths. For a complete view of keys available in the TOML document, use [dottedKeySet] or
   * [keyPathSet].
   *
   * @return A set containing the keys of this table.
   */
  fun keySet(): Set<String>

  /**
   * Get all the dotted keys of this table.
   *
   * Paths to intermediary and empty tables are not returned. To include these, use
   * [dottedKeySet] with a `true` argument.
   *
   * @return A set containing all the dotted keys of this table.
   */
  fun dottedKeySet(): Set<String> =
    keyPathSet().stream().map { Toml.joinKeyPath(it) }.collect(Collectors.toSet())

  /**
   * Get all the dotted keys of this table.
   *
   * @param includeTables If `true`, also include paths to intermediary and empty tables.
   * @return A set containing all the dotted keys of this table.
   */
  fun dottedKeySet(includeTables: Boolean): Set<String> =
    keyPathSet(includeTables).stream().map { Toml.joinKeyPath(it) }.collect(Collectors.toSet())

  /**
   * Get all the paths in this table.
   *
   * Paths to intermediary and empty tables are not returned. To include these, use
   * [keyPathSet] with a `true` argument.
   *
   * @return A set containing all the key paths of this table.
   */
  fun keyPathSet(): Set<List<String>> = keyPathSet(false)

  /**
   * Get all the paths in this table.
   *
   * @param includeTables If `true`, also include paths to intermediary and empty tables.
   * @return A set containing all the key paths of this table.
   */
  fun keyPathSet(includeTables: Boolean): Set<List<String>>

  /**
   * Get a value from the TOML document.
   *
   * @param dottedKey A dotted key (e.g. `"server.address.port"`).
   * @return The value, or `null` if no value was set in the TOML document.
   * @throws IllegalArgumentException If the key cannot be parsed.
   * @throws TomlInvalidTypeException If any element of the path preceding the final key is not a
   *     table.
   */
  fun get(dottedKey: String): Any? = get(Parser.parseDottedKey(dottedKey))

  /**
   * Get a value from the TOML document.
   *
   * @param path The key path.
   * @return The value, or `null` if no value was set in the TOML document.
   * @throws TomlInvalidTypeException If any element of the path preceding the final key is not a
   *     table.
   */
  fun get(path: List<String>): Any?

  /**
   * Get the position where a key is defined in the TOML document.
   *
   * @param dottedKey A dotted key (e.g. `"server.address.port"`).
   * @return The input position, or `null` if the key was not set in the TOML document.
   * @throws IllegalArgumentException If the key cannot be parsed.
   * @throws TomlInvalidTypeException If any element of the path preceding the final key is not a
   *     table.
   */
  fun inputPositionOf(dottedKey: String): TomlPosition? = inputPositionOf(Parser.parseDottedKey(dottedKey))

  /**
   * Get the position where a key is defined in the TOML document.
   *
   * @param path The key path.
   * @return The input position, or `null` if the key was not set in the TOML document.
   * @throws TomlInvalidTypeException If any element of the path preceding the final key is not a
   *     table.
   */
  fun inputPositionOf(path: List<String>): TomlPosition?

  /**
   * Check if a value in the TOML document is a string.
   */
  fun isString(dottedKey: String): Boolean = isString(Parser.parseDottedKey(dottedKey))

  fun isString(path: List<String>): Boolean {
    val value: Any? = try {
      get(path)
    } catch (e: TomlInvalidTypeException) {
      return false
    }
    return value is String
  }

  fun getString(dottedKey: String): String? = getString(Parser.parseDottedKey(dottedKey))

  fun getString(path: List<String>): String? {
    val value = get(path) ?: return null
    if (value !is String) {
      throw TomlInvalidTypeException("Value of '${joinKeyPath(path)}' is a ${TomlType.typeNameFor(value)}")
    }
    return value
  }

  fun getString(dottedKey: String, defaultValue: Supplier<String>): String =
    getString(Parser.parseDottedKey(dottedKey), defaultValue)

  fun getString(path: List<String>, defaultValue: Supplier<String>): String {
    val value = getString(path)
    return value ?: defaultValue.get()
  }

  fun isLong(dottedKey: String): Boolean = isLong(Parser.parseDottedKey(dottedKey))

  fun isLong(path: List<String>): Boolean {
    val value: Any? = try {
      get(path)
    } catch (e: TomlInvalidTypeException) {
      return false
    }
    return value is Long
  }

  fun getLong(dottedKey: String): Long? = getLong(Parser.parseDottedKey(dottedKey))

  fun getLong(path: List<String>): Long? {
    val value = get(path) ?: return null
    if (value !is Long) {
      throw TomlInvalidTypeException("Value of '${joinKeyPath(path)}' is a ${TomlType.typeNameFor(value)}")
    }
    return value
  }

  fun getLong(dottedKey: String, defaultValue: LongSupplier): Long =
    getLong(Parser.parseDottedKey(dottedKey), defaultValue)

  fun getLong(path: List<String>, defaultValue: LongSupplier): Long {
    val value = getLong(path)
    return value ?: defaultValue.asLong
  }

  fun isDouble(dottedKey: String): Boolean = isDouble(Parser.parseDottedKey(dottedKey))

  fun isDouble(path: List<String>): Boolean {
    val value: Any? = try {
      get(path)
    } catch (e: TomlInvalidTypeException) {
      return false
    }
    return value is Double
  }

  fun getDouble(dottedKey: String): Double? = getDouble(Parser.parseDottedKey(dottedKey))

  fun getDouble(path: List<String>): Double? {
    val value = get(path) ?: return null
    if (value !is Double) {
      throw TomlInvalidTypeException("Value of '${joinKeyPath(path)}' is a ${TomlType.typeNameFor(value)}")
    }
    return value
  }

  fun getDouble(dottedKey: String, defaultValue: DoubleSupplier): Double =
    getDouble(Parser.parseDottedKey(dottedKey), defaultValue)

  fun getDouble(path: List<String>, defaultValue: DoubleSupplier): Double {
    val value = getDouble(path)
    return value ?: defaultValue.asDouble
  }

  fun isBoolean(dottedKey: String): Boolean = isBoolean(Parser.parseDottedKey(dottedKey))

  fun isBoolean(path: List<String>): Boolean {
    val value: Any? = try {
      get(path)
    } catch (e: TomlInvalidTypeException) {
      return false
    }
    return value is Boolean
  }

  fun getBoolean(dottedKey: String): Boolean? = getBoolean(Parser.parseDottedKey(dottedKey))

  fun getBoolean(path: List<String>): Boolean? {
    val value = get(path) ?: return null
    if (value !is Boolean) {
      throw TomlInvalidTypeException("Value of '${joinKeyPath(path)}' is a ${TomlType.typeNameFor(value)}")
    }
    return value
  }

  fun getBoolean(dottedKey: String, defaultValue: BooleanSupplier): Boolean =
    getBoolean(Parser.parseDottedKey(dottedKey), defaultValue)

  fun getBoolean(path: List<String>, defaultValue: BooleanSupplier): Boolean {
    val value = getBoolean(path)
    return value ?: defaultValue.asBoolean
  }

  fun isOffsetDateTime(dottedKey: String): Boolean = isOffsetDateTime(Parser.parseDottedKey(dottedKey))

  fun isOffsetDateTime(path: List<String>): Boolean {
    val value: Any? = try {
      get(path)
    } catch (e: TomlInvalidTypeException) {
      return false
    }
    return value is OffsetDateTime
  }

  fun getOffsetDateTime(dottedKey: String): OffsetDateTime? =
    getOffsetDateTime(Parser.parseDottedKey(dottedKey))

  fun getOffsetDateTime(path: List<String>): OffsetDateTime? {
    val value = get(path) ?: return null
    if (value !is OffsetDateTime) {
      throw TomlInvalidTypeException("Value of '${joinKeyPath(path)}' is a ${TomlType.typeNameFor(value)}")
    }
    return value
  }

  fun getOffsetDateTime(dottedKey: String, defaultValue: Supplier<OffsetDateTime>): OffsetDateTime =
    getOffsetDateTime(Parser.parseDottedKey(dottedKey), defaultValue)

  fun getOffsetDateTime(path: List<String>, defaultValue: Supplier<OffsetDateTime>): OffsetDateTime {
    val value = getOffsetDateTime(path)
    return value ?: defaultValue.get()
  }

  fun isLocalDateTime(dottedKey: String): Boolean = isLocalDateTime(Parser.parseDottedKey(dottedKey))

  fun isLocalDateTime(path: List<String>): Boolean {
    val value: Any? = try {
      get(path)
    } catch (e: TomlInvalidTypeException) {
      return false
    }
    return value is LocalDateTime
  }

  fun getLocalDateTime(dottedKey: String): LocalDateTime? =
    getLocalDateTime(Parser.parseDottedKey(dottedKey))

  fun getLocalDateTime(path: List<String>): LocalDateTime? {
    val value = get(path) ?: return null
    if (value !is LocalDateTime) {
      throw TomlInvalidTypeException("Value of '${joinKeyPath(path)}' is a ${TomlType.typeNameFor(value)}")
    }
    return value
  }

  fun getLocalDateTime(dottedKey: String, defaultValue: Supplier<LocalDateTime>): LocalDateTime =
    getLocalDateTime(Parser.parseDottedKey(dottedKey), defaultValue)

  fun getLocalDateTime(path: List<String>, defaultValue: Supplier<LocalDateTime>): LocalDateTime {
    val value = getLocalDateTime(path)
    return value ?: defaultValue.get()
  }

  fun isLocalDate(dottedKey: String): Boolean = isLocalDate(Parser.parseDottedKey(dottedKey))

  fun isLocalDate(path: List<String>): Boolean {
    val value: Any? = try {
      get(path)
    } catch (e: TomlInvalidTypeException) {
      return false
    }
    return value is LocalDate
  }

  fun getLocalDate(dottedKey: String): LocalDate? = getLocalDate(Parser.parseDottedKey(dottedKey))

  fun getLocalDate(path: List<String>): LocalDate? {
    val value = get(path) ?: return null
    if (value !is LocalDate) {
      throw TomlInvalidTypeException("Value of '${joinKeyPath(path)}' is a ${TomlType.typeNameFor(value)}")
    }
    return value
  }

  fun getLocalDate(dottedKey: String, defaultValue: Supplier<LocalDate>): LocalDate =
    getLocalDate(Parser.parseDottedKey(dottedKey), defaultValue)

  fun getLocalDate(path: List<String>, defaultValue: Supplier<LocalDate>): LocalDate {
    val value = getLocalDate(path)
    return value ?: defaultValue.get()
  }

  fun isLocalTime(dottedKey: String): Boolean = isLocalTime(Parser.parseDottedKey(dottedKey))

  fun isLocalTime(path: List<String>): Boolean {
    val value: Any? = try {
      get(path)
    } catch (e: TomlInvalidTypeException) {
      return false
    }
    return value is LocalTime
  }

  fun getLocalTime(dottedKey: String): LocalTime? = getLocalTime(Parser.parseDottedKey(dottedKey))

  fun getLocalTime(path: List<String>): LocalTime? {
    val value = get(path) ?: return null
    if (value !is LocalTime) {
      throw TomlInvalidTypeException("Value of '${joinKeyPath(path)}' is a ${TomlType.typeNameFor(value)}")
    }
    return value
  }

  fun getLocalTime(dottedKey: String, defaultValue: Supplier<LocalTime>): LocalTime =
    getLocalTime(Parser.parseDottedKey(dottedKey), defaultValue)

  fun getLocalTime(path: List<String>, defaultValue: Supplier<LocalTime>): LocalTime {
    val value = getLocalTime(path)
    return value ?: defaultValue.get()
  }

  fun isArray(dottedKey: String): Boolean = isArray(Parser.parseDottedKey(dottedKey))

  fun isArray(path: List<String>): Boolean {
    val value: Any? = try {
      get(path)
    } catch (e: TomlInvalidTypeException) {
      return false
    }
    return value is TomlArray
  }

  fun getArray(dottedKey: String): TomlArray? = getArray(Parser.parseDottedKey(dottedKey))

  fun getArray(path: List<String>): TomlArray? {
    val value = get(path) ?: return null
    if (value !is TomlArray) {
      throw TomlInvalidTypeException("Value of '${joinKeyPath(path)}' is a ${TomlType.typeNameFor(value)}")
    }
    return value
  }

  fun getArrayOrEmpty(dottedKey: String): TomlArray = getArrayOrEmpty(Parser.parseDottedKey(dottedKey))

  fun getArrayOrEmpty(path: List<String>): TomlArray {
    val value = getArray(path)
    return value ?: MutableTomlArray.EMPTY
  }

  fun isTable(dottedKey: String): Boolean = isTable(Parser.parseDottedKey(dottedKey))

  fun isTable(path: List<String>): Boolean {
    val value: Any? = try {
      get(path)
    } catch (e: TomlInvalidTypeException) {
      return false
    }
    return value is TomlTable
  }

  fun getTable(dottedKey: String): TomlTable? = getTable(Parser.parseDottedKey(dottedKey))

  fun getTable(path: List<String>): TomlTable? {
    val value = get(path) ?: return null
    if (value !is TomlTable) {
      throw TomlInvalidTypeException("Value of '${joinKeyPath(path)}' is a ${TomlType.typeNameFor(value)}")
    }
    return value
  }

  fun getTableOrEmpty(dottedKey: String): TomlTable = getTableOrEmpty(Parser.parseDottedKey(dottedKey))

  fun getTableOrEmpty(path: List<String>): TomlTable {
    val value = getTable(path)
    return value ?: MutableTomlTable.EMPTY
  }

  /**
   * Get the elements of this array as a [Map].
   *
   * Note that this does not do a deep conversion. If this array contains tables or arrays, they
   * will be of type [TomlTable] or [TomlArray] respectively.
   *
   * @return The elements of this array as a [Map].
   */
  fun toMap(): Map<String, Any>

  /**
   * Return a representation of this table using JSON.
   *
   * @return A JSON representation of this table.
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
   * Append a JSON representation of this table to the appendable output.
   *
   * @param appendable The appendable output.
   * @throws IOException If an IO error occurs.
   */
  @Throws(IOException::class)
  fun toJson(appendable: Appendable) {
    JsonSerializer.toJson(this, appendable)
  }
}
