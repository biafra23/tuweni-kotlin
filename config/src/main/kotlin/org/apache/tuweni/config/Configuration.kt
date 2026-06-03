// Copyright The Tuweni Authors
// SPDX-License-Identifier: Apache-2.0
package org.apache.tuweni.config

import org.apache.tuweni.toml.Toml
import java.io.IOException
import java.io.InputStream
import java.io.UncheckedIOException
import java.nio.file.Files
import java.nio.file.Path

/** Represents collection of configuration properties, optionally validated against a schema. */
interface Configuration {

  /**
   * Returns true if the document has errors.
   *
   * @return `true` if the TOML document contained errors.
   */
  fun hasErrors(): Boolean = errors().isNotEmpty()

  /**
   * The errors that occurred during parsing.
   *
   * @return A list of errors.
   */
  fun errors(): List<ConfigurationError>

  /**
   * Get a TOML-formatted representation of this configuration.
   *
   * @return A TOML-formatted representation.
   */
  fun toToml(): String {
    val builder = StringBuilder()
    try {
      toToml(builder)
    } catch (e: IOException) {
      // Not reachable
      throw UncheckedIOException(e)
    }
    return builder.toString()
  }

  /**
   * Save a configuration to a TOML-formatted file.
   *
   * If necessary, parent directories for the output file will be created.
   *
   * @param path The file path to write the TOML-formatted output to.
   * @throws IOException If the file cannot be written.
   */
  @Throws(IOException::class)
  fun toToml(path: Path) {
    Files.createDirectories(path.parent)
    Files.newBufferedWriter(path).use { writer ->
      toToml(writer)
    }
  }

  /**
   * Writes a configuration in TOML format.
   *
   * @param appendable The output to write to.
   * @throws IOException If the file cannot be written.
   */
  @Throws(IOException::class)
  fun toToml(appendable: Appendable)

  /**
   * The keys of all entries present in this configuration.
   *
   * @return The keys of all entries in this configuration.
   */
  fun keySet(): Set<String>

  /**
   * The keys of all entries present in this configuration under a given prefix.
   *
   * @param prefix The prefix for all the matching keys
   * @return The keys of all entries in this configuration under a given prefix.
   */
  fun keySet(prefix: String): Set<String>

  /**
   * The names of the sections defined under a given prefix.
   *
   * @param prefix the key prefix
   * @return The names of the sections defined under a given prefix.
   */
  fun sections(prefix: String): Set<String>

  /**
   * Provides a section of the configuration
   *
   * @param name the name of the section
   * @return the section of the configuration.
   */
  fun getConfigurationSection(name: String): Configuration

  /**
   * Check if a key is set in this configuration.
   *
   * @param key A configuration key (e.g. `"server.address.hostname"`).
   * @return `true` if the entry is present in this configuration.
   * @throws IllegalArgumentException If the key cannot be parsed.
   */
  fun contains(key: String): Boolean

  /**
   * Get an object from this configuration.
   *
   * @param key A configuration key (e.g. `"server.address.hostname"`).
   * @return The value, or `null` if no value was set in the configuration.
   * @throws IllegalArgumentException If the key cannot be parsed.
   */
  fun get(key: String): Any?

  /**
   * Get the position where a key is defined in the TOML document.
   *
   * @param key A configuration key (e.g. `"server.address.port"`).
   * @return The input position, or `null` if the key was not set in this configuration.
   * @throws IllegalArgumentException If the key cannot be parsed.
   */
  fun inputPositionOf(key: String): DocumentPosition?

  /**
   * Get a string from this configuration.
   *
   * @param key A configuration key (e.g. `"server.address.hostname"`).
   * @return The value.
   * @throws IllegalArgumentException If the key cannot be parsed.
   * @throws InvalidConfigurationPropertyTypeException If the value is not a string.
   * @throws NoConfigurationPropertyException If the key was not set in the configuration.
   */
  fun getString(key: String): String

  /**
   * Get an integer from this configuration.
   *
   * @param key A configuration key (e.g. `"server.address.port"`).
   * @return The value.
   * @throws IllegalArgumentException If the key cannot be parsed.
   * @throws InvalidConfigurationPropertyTypeException If the value is not an integer.
   * @throws NoConfigurationPropertyException If the key was not set in the configuration.
   */
  fun getInteger(key: String): Int

  /**
   * Get a long from this configuration.
   *
   * @param key A configuration key (e.g. `"server.address.port"`).
   * @return The value.
   * @throws IllegalArgumentException If the key cannot be parsed.
   * @throws InvalidConfigurationPropertyTypeException If the value is not a long.
   * @throws NoConfigurationPropertyException If the key was not set in the configuration.
   */
  fun getLong(key: String): Long

  /**
   * Get a double from this configuration.
   *
   * @param key A configuration key (e.g. `"server.priority"`).
   * @return The value.
   * @throws IllegalArgumentException If the key cannot be parsed.
   * @throws InvalidConfigurationPropertyTypeException If the value is not a double.
   * @throws NoConfigurationPropertyException If the key was not set in the configuration.
   */
  fun getDouble(key: String): Double

  /**
   * Get a boolean from this configuration.
   *
   * @param key A configuration key (e.g. `"server.active"`).
   * @return The value.
   * @throws IllegalArgumentException If the key cannot be parsed.
   * @throws InvalidConfigurationPropertyTypeException If the value is not a boolean.
   * @throws NoConfigurationPropertyException If the key was not set in the configuration.
   */
  fun getBoolean(key: String): Boolean

  /**
   * Get a map from this configuration.
   *
   * @param key A configuration key (e.g. `"server.active"`).
   * @return The value.
   * @throws IllegalArgumentException If the key cannot be parsed.
   * @throws InvalidConfigurationPropertyTypeException If the value is not a map.
   * @throws NoConfigurationPropertyException If the key was not set in the configuration.
   */
  fun getMap(key: String): Map<String, Any>

  /**
   * Get a list from this configuration.
   *
   * @param key A configuration key (e.g. `"server.common_names"`).
   * @return The value.
   * @throws IllegalArgumentException If the key cannot be parsed.
   * @throws InvalidConfigurationPropertyTypeException If the value is not a list.
   * @throws NoConfigurationPropertyException If the key was not set in the configuration.
   */
  fun getList(key: String): List<Any>

  /**
   * Get a list of strings from this configuration.
   */
  fun getListOfString(key: String): List<String>

  /**
   * Get a list of integers from this configuration.
   */
  fun getListOfInteger(key: String): List<Int>

  /**
   * Get a list of longs from this configuration.
   */
  fun getListOfLong(key: String): List<Long>

  /**
   * Get a list of doubles from this configuration.
   */
  fun getListOfDouble(key: String): List<Double>

  /**
   * Get a list of booleans from this configuration.
   */
  fun getListOfBoolean(key: String): List<Boolean>

  /**
   * Get a list of maps from this configuration.
   */
  fun getListOfMap(key: String): List<Map<String, Any>>

  companion object {

    /**
     * Read a configuration from a TOML-formatted string.
     *
     * @param toml A TOML-formatted string.
     * @return A Configuration loaded from the TOML file.
     */
    @JvmStatic
    fun fromToml(toml: String): Configuration = fromToml(toml, null)

    /**
     * Read a configuration from a TOML-formatted string, associated with a validation schema.
     *
     * @param toml A TOML-formatted string.
     * @param schema The validation schema for the configuration.
     * @return A Configuration loaded from the TOML file.
     */
    @JvmStatic
    fun fromToml(toml: String, schema: Schema?): Configuration =
      TomlBackedConfiguration(Toml.parse(toml), schema)

    /**
     * Loads a configuration from a TOML-formatted file.
     *
     * @param file The path of the TOML-formatted configuration file.
     * @return A Configuration loaded from the TOML file.
     * @throws IOException If an IO error occurs.
     */
    @JvmStatic
    @Throws(IOException::class)
    fun fromToml(file: Path): Configuration = fromToml(file, null)

    /**
     * Loads a configuration from a file, associated with a validation schema.
     *
     * @param file The path of the TOML-formatted configuration file.
     * @param schema The validation schema for the configuration.
     * @return A Configuration loaded from the TOML file.
     * @throws IOException If an IO error occurs.
     */
    @JvmStatic
    @Throws(IOException::class)
    fun fromToml(file: Path, schema: Schema?): Configuration =
      TomlBackedConfiguration(Toml.parse(file), schema)

    /**
     * Loads a configuration from a TOML-formatted file.
     *
     * @param `is` An input stream providing TOML-formatted configuration.
     * @return A Configuration loaded from the TOML file.
     * @throws IOException If an IO error occurs.
     */
    @JvmStatic
    @Throws(IOException::class)
    fun fromToml(`is`: InputStream): Configuration = fromToml(`is`, null)

    /**
     * Loads a configuration from a file, associated with a validation schema.
     *
     * @param `is` An input stream providing TOML-formatted configuration.
     * @param schema The validation schema for the configuration.
     * @return A Configuration loaded from the TOML file.
     * @throws IOException If an IO error occurs.
     */
    @JvmStatic
    @Throws(IOException::class)
    fun fromToml(`is`: InputStream, schema: Schema?): Configuration =
      TomlBackedConfiguration(Toml.parse(`is`), schema)

    /**
     * Get an empty configuration, with no values.
     *
     * @return An empty configuration, with no values.
     */
    @JvmStatic
    fun empty(): Configuration = EmptyConfiguration.EMPTY

    /**
     * Get an empty configuration, associated with a validation schema.
     *
     * @param schema The validation schema for the configuration.
     * @return An empty configuration.
     */
    @JvmStatic
    fun empty(schema: Schema?): Configuration = EmptyConfiguration(schema)

    /**
     * Get the canonical form of a configuration key.
     *
     * @param key A configuration key (e.g. `"server.flags"`).
     * @return The canonical form of the key.
     * @throws IllegalArgumentException If the key cannot be parsed.
     */
    @JvmStatic
    fun canonicalKey(key: String): String = Toml.canonicalDottedKey(key)
  }
}
