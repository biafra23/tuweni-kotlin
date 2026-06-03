// Copyright The Tuweni Authors
// SPDX-License-Identifier: Apache-2.0
package org.apache.tuweni.config

import java.util.stream.Stream

/** A schema for a configuration, providing default values and validation rules. */
class Schema internal constructor(
  private val propertyDescriptions: Map<String, String>,
  private val propertyDefaults: Map<String, Any>,
  private val propertyValidators: Map<String, PropertyValidator<Any>>,
  private val configurationValidators: List<ConfigurationValidator>,
  private val subSections: Map<String, Schema>,
) {

  /**
   * The keys of all defaults provided by this schema.
   *
   * @return The keys for all defaults provided by this schema.
   */
  fun defaultsKeySet(): Set<String> = propertyDefaults.keys

  /**
   * The keys of all defaults provided by this schema.
   *
   * @param prefix the prefix the keys must match.
   * @return The keys for all defaults provided by this schema.
   */
  fun defaultsKeySet(prefix: String): Set<String> =
    propertyDefaults.keys.filter { it.startsWith(prefix) }.toSet()

  /**
   * Get the description for a key.
   *
   * @param key A configuration key (e.g. `"server.address.hostname"`).
   * @return A description associated with the key, or null if no description is available.
   */
  fun description(key: String): String? = propertyDescriptions[key]

  /**
   * Check if a key has a default provided by this schema.
   *
   * @param key A configuration key (e.g. `"server.address.hostname"`).
   * @return `true` if this schema provides a default value for the key.
   */
  fun hasDefault(key: String): Boolean = propertyDefaults.containsKey(key)

  /**
   * Get a default value from this configuration.
   *
   * @param key A configuration key (e.g. `"server.address.hostname"`).
   * @return The value, or null if no default was available.
   */
  fun getDefault(key: String): Any? = propertyDefaults[key]

  /**
   * Get a default value from this configuration as a string.
   *
   * @param key A configuration key (e.g. `"server.address.hostname"`).
   * @return The value, or null if no default was available.
   * @throws InvalidConfigurationPropertyTypeException If the default value is not a string.
   */
  fun getDefaultString(key: String): String? = getTypedDefault(key, String::class.java, "string")

  /**
   * Get a default value from this configuration as a integer.
   *
   * @param key A configuration key (e.g. `"server.address.port"`).
   * @return The value, or null if no default was available.
   * @throws InvalidConfigurationPropertyTypeException If the default value is not an integer.
   */
  fun getDefaultInteger(key: String): Int? {
    val obj = propertyDefaults[key] ?: return null
    if (obj is Int) {
      return obj
    }
    if (obj is Long) {
      if (obj > Int.MAX_VALUE) {
        throw InvalidConfigurationPropertyTypeException(
          null,
          "Value of property '$key' is too large for an integer",
        )
      }
      return obj.toInt()
    }
    throw InvalidConfigurationPropertyTypeException(
      null,
      "Property at '$key' was not an integer",
    )
  }

  /**
   * Get a default value from this configuration as a long.
   *
   * @param key A configuration key (e.g. `"server.address.port"`).
   * @return The value, or null if no default was available.
   * @throws InvalidConfigurationPropertyTypeException If the default value is not a long.
   */
  fun getDefaultLong(key: String): Long? {
    val obj = propertyDefaults[key] ?: return null
    if (obj is Long) {
      return obj
    }
    if (obj is Int) {
      return obj.toLong()
    }
    throw InvalidConfigurationPropertyTypeException(
      null,
      "Property at '$key' was not a long",
    )
  }

  /**
   * Get a default value from this configuration as a double.
   *
   * @param key A configuration key (e.g. `"server.priority"`).
   * @return The value, or null if no default was available.
   * @throws InvalidConfigurationPropertyTypeException If the default value is not a double.
   */
  fun getDefaultDouble(key: String): Double? = getTypedDefault(key, Double::class.javaObjectType, "double")

  /**
   * Get a default value from this configuration as a boolean.
   *
   * @param key A configuration key (e.g. `"server.active"`).
   * @return The value, or null if no default was available.
   * @throws InvalidConfigurationPropertyTypeException If the default value is not a boolean.
   */
  fun getDefaultBoolean(key: String): Boolean? = getTypedDefault(key, Boolean::class.javaObjectType, "boolean")

  /**
   * Get a default value from this configuration as a map.
   *
   * @param key A configuration key (e.g. `"server.active"`).
   * @return The value, or null if no default was available.
   * @throws InvalidConfigurationPropertyTypeException If the default value is not a map.
   */
  @Suppress("UNCHECKED_CAST")
  fun getDefaultMap(key: String): Map<String, Any>? =
    getTypedDefault(key, Map::class.java, "map") as Map<String, Any>?

  /**
   * Get a default value from this configuration as a list.
   *
   * @param key A configuration key (e.g. `"server.common_names"`).
   * @return The value, or null if no default was available.
   * @throws IllegalArgumentException If the key cannot be parsed.
   * @throws InvalidConfigurationPropertyTypeException If the default value is not a list.
   */
  @Suppress("UNCHECKED_CAST")
  fun getDefaultList(key: String): List<Any>? {
    val obj = propertyDefaults[key] ?: return null
    if (obj is List<*>) {
      return obj as List<Any>
    }
    throw InvalidConfigurationPropertyTypeException(
      null,
      "Property at '$key' is not a list",
    )
  }

  /**
   * Get a default value from this configuration as a list of strings.
   *
   * @param key A configuration key (e.g. `"server.common_names"`).
   * @return The value, or null if no default was available.
   * @throws InvalidConfigurationPropertyTypeException If the default value is not a list of
   *     strings.
   */
  fun getDefaultListOfString(key: String): List<String>? =
    getListDefault(key, String::class.java, "strings")

  /**
   * Get a default value from this configuration as a list of integers.
   *
   * @param key A configuration key (e.g. `"server.address.ports"`).
   * @return The value, or null if no default was available.
   * @throws InvalidConfigurationPropertyTypeException If the default value is not a list of
   *     integers.
   */
  @Suppress("UNCHECKED_CAST")
  fun getDefaultListOfInteger(key: String): List<Int>? {
    val obj = propertyDefaults[key] ?: return null
    if (obj is List<*>) {
      if (obj.isEmpty() || obj[0] is Int) {
        return obj as List<Int>
      }
      if (obj[0] is Long) {
        return obj.indices.map { i ->
          val longValue = obj[i] as Long?
          if (longValue == null) {
            null
          } else {
            if (longValue > Int.MAX_VALUE) {
              throw InvalidConfigurationPropertyTypeException(
                null,
                "Value of property '$key', index $i, is too large for an integer",
              )
            }
            longValue.toInt()
          }
        } as List<Int>
      }
    }
    throw InvalidConfigurationPropertyTypeException(
      null,
      "Property at '$key' was not a list of integers",
    )
  }

  /**
   * Get a default value from this configuration as a list of longs.
   *
   * @param key A configuration key (e.g. `"server.address.ports"`).
   * @return The value, or null if no default was available.
   * @throws InvalidConfigurationPropertyTypeException If the default value is not a list of longs.
   */
  @Suppress("UNCHECKED_CAST")
  fun getDefaultListOfLong(key: String): List<Long>? {
    val obj = propertyDefaults[key] ?: return null
    if (obj is List<*>) {
      if (obj.isEmpty() || obj[0] is Long) {
        return obj as List<Long>
      }
      if (obj[0] is Int) {
        return (obj as List<Int?>).map { i -> i?.toLong() } as List<Long>
      }
    }
    throw InvalidConfigurationPropertyTypeException(
      null,
      "Property at '$key' was not a list of longs",
    )
  }

  /**
   * Get a default value from this configuration as a list of doubles.
   *
   * @param key A configuration key (e.g. `"server.priorities"`).
   * @return The value, or null if no default was available.
   * @throws InvalidConfigurationPropertyTypeException If the default value is not a list of
   *     doubles.
   */
  fun getDefaultListOfDouble(key: String): List<Double>? =
    getListDefault(key, Double::class.javaObjectType, "doubles")

  /**
   * Get a default value from this configuration as a list of booleans.
   *
   * @param key A configuration key (e.g. `"server.flags"`).
   * @return The value, or null if no default was available.
   * @throws InvalidConfigurationPropertyTypeException If the default value is not a list of
   *     booleans.
   */
  fun getDefaultListOfBoolean(key: String): List<Boolean>? =
    getListDefault(key, Boolean::class.javaObjectType, "booleans")

  /**
   * Get a default value from this configuration as a list of maps.
   *
   * @param key A configuration key (e.g. `"mainnet.servers"`).
   * @return The value, or null if no default was available.
   * @throws InvalidConfigurationPropertyTypeException If the default value is not a list of maps.
   */
  fun getDefaultListOfMap(key: String): List<Map<String, Any>>? =
    getListDefault(key, Map::class.java, "maps")

  private fun <T> getTypedDefault(key: String, clazz: Class<T>, typeName: String): T? {
    val obj = propertyDefaults[key] ?: return null
    if (clazz.isInstance(obj)) {
      return clazz.cast(obj)
    }
    throw InvalidConfigurationPropertyTypeException(
      null,
      "Property at '$key' was not a $typeName",
    )
  }

  @Suppress("UNCHECKED_CAST")
  private fun <T> getListDefault(key: String, listType: Class<*>, typeName: String): List<T>? {
    val obj = propertyDefaults[key] ?: return null
    if (obj is List<*>) {
      if (obj.isEmpty() || listType.isInstance(obj[0])) {
        return obj as List<T>
      }
    }
    throw InvalidConfigurationPropertyTypeException(
      null,
      "Property at '$key' was not a list of $typeName",
    )
  }

  /**
   * Validate a configuration against this schema.
   *
   * The validations are done incrementally as the stream is consumed. Use `.limit(...)` on
   * the stream to control the maximum number of validation errors to receive.
   *
   * @param configuration The configuration to validate.
   * @return A stream containing any errors encountered during validation.
   */
  fun validate(configuration: Configuration): Stream<ConfigurationError> {
    val propertyErrors: Stream<ConfigurationError> =
      propertyValidators.entries.stream().flatMap { e ->
        val key = e.key
        val validator = e.value
        val value = configuration.get(key)
        val position = configuration.inputPositionOf(key)
        val errors = validator.validate(key, position, value)
        errors.stream()
      }

    val configErrors: Stream<ConfigurationError> =
      configurationValidators.stream().flatMap { v ->
        val errors = v.validate(configuration)
        errors.stream()
      }

    return Stream.concat(propertyErrors, configErrors)
  }

  fun getSubSectionPrefix(key: String): String? {
    val schema = subSections[key]
    if (schema != null) {
      return key
    }
    if (key.contains(".")) {
      return getSubSectionPrefix(key.substring(0, key.lastIndexOf(".")))
    }
    return null
  }

  fun getSubSection(name: String): Schema {
    val schema = subSections[name]
    if (schema != null) {
      return schema
    }
    if (name.contains(".")) {
      return getSubSection(name.substring(0, name.lastIndexOf(".")))
    }
    return this
  }

  companion object {
    @JvmField
    internal val EMPTY: Schema = Schema(emptyMap(), emptyMap(), emptyMap(), emptyList(), emptyMap())
  }
}
