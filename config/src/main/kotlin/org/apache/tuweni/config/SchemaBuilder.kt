// Copyright The Tuweni Authors
// SPDX-License-Identifier: Apache-2.0
package org.apache.tuweni.config

import org.apache.tuweni.config.Configuration.Companion.canonicalKey

/**
 * This interface allows customers to determine a schema to associate with a configuration to
 * validate the entries read from configuration files, and provide default values if no value is
 * present in the configuration file.
 */
class SchemaBuilder {

  private val propertyDescriptions = HashMap<String, String>()
  private val propertyDefaults = HashMap<String, Any>()
  private val propertyValidators = HashMap<String, PropertyValidator<Any>>()
  private val configurationValidators = ArrayList<ConfigurationValidator>()
  private val subSections = HashMap<String, Schema>()

  /**
   * Provide documentation for a property.
   *
   * @param key The configuration property key.
   * @param description The description to associate with the property.
   * @return This builder.
   * @throws IllegalArgumentException If the key cannot be parsed.
   */
  fun documentProperty(key: String, description: String): SchemaBuilder {
    propertyDescriptions[canonicalKey(key)] = description
    return this
  }

  /**
   * Provide a default value for a property.
   *
   * @param key The configuration property key.
   * @param value The default value for the property.
   * @return This builder.
   * @throws IllegalArgumentException If the key cannot be parsed.
   */
  fun addDefault(key: String, value: Any): SchemaBuilder {
    propertyDefaults[canonicalKey(key)] = value
    return this
  }

  /**
   * Add a property validation to this schema.
   *
   * @param key The configuration property key.
   * @param validator A validator for the property.
   * @return This builder.
   * @throws IllegalArgumentException If the key cannot be parsed.
   */
  fun validateProperty(key: String, validator: PropertyValidator<Any>): SchemaBuilder {
    propertyValidators[canonicalKey(key)] = validator
    return this
  }

  /**
   * Add a configuration validator to the schema.
   *
   * @param validator A configuration validator.
   * @return This builder.
   */
  fun validateConfiguration(validator: ConfigurationValidator): SchemaBuilder {
    configurationValidators.add(validator)
    return this
  }

  /**
   * Add a string property to the schema.
   *
   * @param key The configuration property key.
   * @param defaultValue A default value for the property or null if no default is provided.
   * @param description The description to associate with this property, or null if no documentation
   *     is provided.
   * @param validator A validator for the property, or null if no validator is provided.
   * @return This builder.
   * @throws IllegalArgumentException If the key cannot be parsed.
   */
  fun addString(
    key: String,
    defaultValue: String?,
    description: String?,
    validator: PropertyValidator<in String>?,
  ): SchemaBuilder = addScalar(String::class.java, "string", key, defaultValue, description, validator)

  /**
   * Add an integer property to the schema.
   *
   * @param key The configuration property key.
   * @param defaultValue A default value for the property or null if no default is provided.
   * @param description The description to associate with this property, or null if no documentation
   *     is provided.
   * @param validator A validator for the property, or null if no validator is provided.
   * @return This builder.
   * @throws IllegalArgumentException If the key cannot be parsed.
   */
  fun addInteger(
    key: String,
    defaultValue: Int?,
    description: String?,
    validator: PropertyValidator<in Int>?,
  ): SchemaBuilder {
    if (defaultValue != null) {
      addDefault(key, defaultValue)
    }
    if (description != null) {
      documentProperty(key, description)
    }
    validateProperty(
      key,
      PropertyValidator { canonicalKey, position, value ->
        if (!(value == null || value is Int || value is Long)) {
          return@PropertyValidator listOf(
            ConfigurationError(position, "Property at '$canonicalKey' requires an integer"),
          )
        }
        if (validator == null || (defaultValue != null && value == null)) {
          return@PropertyValidator emptyList()
        }
        val intValue: Int? = if (value is Long) {
          if (value > Int.MAX_VALUE) {
            return@PropertyValidator listOf(
              ConfigurationError(
                position,
                "Value of property '$canonicalKey' is too large for an integer",
              ),
            )
          }
          value.toInt()
        } else {
          value as Int?
        }
        validator.validate(canonicalKey, position, intValue)
      },
    )
    return this
  }

  /**
   * Add a long property to the schema.
   *
   * @param key The configuration property key.
   * @param defaultValue A default value for the property or null if no default is provided.
   * @param description The description to associate with this property, or null if no documentation
   *     is provided.
   * @param validator A validator for the property, or null if no validator is provided.
   * @return This builder.
   * @throws IllegalArgumentException If the key cannot be parsed.
   */
  fun addLong(
    key: String,
    defaultValue: Long?,
    description: String?,
    validator: PropertyValidator<in Long>?,
  ): SchemaBuilder {
    if (defaultValue != null) {
      addDefault(key, defaultValue)
    }
    if (description != null) {
      documentProperty(key, description)
    }
    validateProperty(
      key,
      PropertyValidator { vkey, position, value ->
        if (!(value == null || value is Long || value is Int)) {
          return@PropertyValidator listOf(
            ConfigurationError(position, "Property at '$vkey' requires a long"),
          )
        }
        if (validator == null || (defaultValue != null && value == null)) {
          return@PropertyValidator emptyList()
        }
        val longValue: Long? = if (value is Int) value.toLong() else value as Long?
        validator.validate(vkey, position, longValue)
      },
    )
    return this
  }

  /**
   * Add a double property to the schema.
   *
   * @param key The configuration property key.
   * @param defaultValue A default value for the property or null if no default is provided.
   * @param description The description to associate with this property, or null if no documentation
   *     is provided.
   * @param validator A validator for the property, or null if no validator is provided.
   * @return This builder.
   * @throws IllegalArgumentException If the key cannot be parsed.
   */
  fun addDouble(
    key: String,
    defaultValue: Double?,
    description: String?,
    validator: PropertyValidator<in Double>?,
  ): SchemaBuilder = addScalar(Double::class.javaObjectType, "double", key, defaultValue, description, validator)

  /**
   * Add a boolean property to the schema.
   *
   * @param key The configuration property key.
   * @param defaultValue A default value for the property or null if no default is provided.
   * @param description The description to associate with this property, or null if no documentation
   *     is provided.
   * @param validator A validator for the property, or null if no validator is provided.
   * @return This builder.
   * @throws IllegalArgumentException If the key cannot be parsed.
   */
  fun addBoolean(
    key: String,
    defaultValue: Boolean?,
    description: String?,
    validator: PropertyValidator<in Boolean>?,
  ): SchemaBuilder = addScalar(Boolean::class.javaObjectType, "boolean", key, defaultValue, description, validator)

  /**
   * Add a list-of-strings property to the schema.
   *
   * @param key The configuration property key.
   * @param defaultValue A default value for the property or null if no default is provided.
   * @param description The description to associate with this property, or null if no documentation
   *     is provided.
   * @param validator A validator for the property, or null if no validator is provided.
   * @return This builder.
   * @throws IllegalArgumentException If the key cannot be parsed.
   */
  fun addListOfString(
    key: String,
    defaultValue: List<String>?,
    description: String?,
    validator: PropertyValidator<in List<String>>?,
  ): SchemaBuilder = addList(String::class.java, "string", key, defaultValue, description, validator)

  /**
   * Add a list-of-integers property to the schema.
   *
   * @param key The configuration property key.
   * @param defaultValue A default value for the property or null if no default is provided.
   * @param description The description to associate with this property, or null if no documentation
   *     is provided.
   * @param validator A validator for the property, or null if no validator is provided.
   * @return This builder.
   * @throws IllegalArgumentException If the key cannot be parsed.
   */
  fun addListOfInteger(
    key: String,
    defaultValue: List<Int>?,
    description: String?,
    validator: PropertyValidator<in List<Int>>?,
  ): SchemaBuilder {
    if (defaultValue != null) {
      require((defaultValue as List<*>).none { it == null }) { "default value list contains null value(s)" }
      addDefault(key, defaultValue)
    }

    if (description != null) {
      documentProperty(key, description)
    }

    validateProperty(
      key,
      PropertyValidator { vkey, position, value ->
        if (value != null && value !is List<*>) {
          return@PropertyValidator listOf(
            ConfigurationError(position, "Property at '$vkey' requires a list of integers"),
          )
        }

        var containsLong = false
        if (value != null) {
          @Suppress("UNCHECKED_CAST")
          val objs = value as List<Any?>
          for (i in objs.indices) {
            val obj = objs[i]
            if (obj == null) {
              return@PropertyValidator listOf(
                ConfigurationError(position, "Value of property '$vkey', index $i, is null"),
              )
            }
            if (obj !is Int && obj !is Long) {
              return@PropertyValidator listOf(
                ConfigurationError(position, "Value of property '$vkey', index $i, is not an integer"),
              )
            }
            if (obj is Long) {
              containsLong = true
              if (obj > Int.MAX_VALUE) {
                return@PropertyValidator listOf(
                  ConfigurationError(
                    position,
                    "Value of property '$vkey', index $i, is too large for an integer",
                  ),
                )
              }
            }
          }
        }

        if (validator == null || (defaultValue != null && value == null)) {
          return@PropertyValidator emptyList()
        }

        if (!containsLong) {
          @Suppress("UNCHECKED_CAST")
          validator.validate(vkey, position, value as List<Int>?)
        } else {
          @Suppress("UNCHECKED_CAST")
          val converted = (value as List<Any>).map { o ->
            when (o) {
              is Int -> o
              is Long -> o.toInt()
              else -> error("unreachable")
            }
          }
          validator.validate(vkey, position, converted)
        }
      },
    )

    return this
  }

  /**
   * Add a list-of-longs property to the schema.
   *
   * @param key The configuration property key.
   * @param defaultValue A default value for the property or null if no default is provided.
   * @param description The description to associate with this property, or null if no documentation
   *     is provided.
   * @param validator A validator for the property, or null if no validator is provided.
   * @return This builder.
   * @throws IllegalArgumentException If the key cannot be parsed.
   */
  fun addListOfLong(
    key: String,
    defaultValue: List<Long>?,
    description: String?,
    validator: PropertyValidator<in List<Long>>?,
  ): SchemaBuilder {
    if (defaultValue != null) {
      require((defaultValue as List<*>).none { it == null }) { "default value list contains null value(s)" }
      addDefault(key, defaultValue)
    }

    if (description != null) {
      documentProperty(key, description)
    }

    validateProperty(
      key,
      PropertyValidator { canonicalKey, position, value ->
        if (value != null && value !is List<*>) {
          return@PropertyValidator listOf(
            ConfigurationError(position, "Property at '$canonicalKey' requires a list of longs"),
          )
        }

        var containsInteger = false
        if (value != null) {
          @Suppress("UNCHECKED_CAST")
          val objs = value as List<Any?>
          for (i in objs.indices) {
            val obj = objs[i]
            if (obj == null) {
              return@PropertyValidator listOf(
                ConfigurationError(position, "Value of property '$canonicalKey', index $i, is null"),
              )
            }
            if (obj !is Long && obj !is Int) {
              return@PropertyValidator listOf(
                ConfigurationError(position, "Value of property '$canonicalKey', index $i, is not a long"),
              )
            }
            containsInteger = containsInteger || obj is Int
          }
        }

        if (validator == null || (defaultValue != null && value == null)) {
          return@PropertyValidator emptyList()
        }

        if (!containsInteger) {
          @Suppress("UNCHECKED_CAST")
          validator.validate(canonicalKey, position, value as List<Long>?)
        } else {
          @Suppress("UNCHECKED_CAST")
          val converted = (value as List<Any>).map { o ->
            when (o) {
              is Long -> o
              is Int -> o.toLong()
              else -> error("unreachable")
            }
          }
          validator.validate(canonicalKey, position, converted)
        }
      },
    )

    return this
  }

  /**
   * Add a list-of-doubles property to the schema.
   *
   * @param key The configuration property key.
   * @param defaultValue A default value for the property or null if no default is provided.
   * @param description The description to associate with this property, or null if no documentation
   *     is provided.
   * @param validator A validator for the property, or null if no validator is provided.
   * @return This builder.
   * @throws IllegalArgumentException If the key cannot be parsed.
   */
  fun addListOfDouble(
    key: String,
    defaultValue: List<Double>?,
    description: String?,
    validator: PropertyValidator<in List<Double>>?,
  ): SchemaBuilder = addList(Double::class.javaObjectType, "double", key, defaultValue, description, validator)

  /**
   * Add a list-of-booleans property to the schema.
   *
   * @param key The configuration property key.
   * @param defaultValue A default value for the property or null if no default is provided.
   * @param description The description to associate with this property, or null if no documentation
   *     is provided.
   * @param validator A validator for the property, or null if no validator is provided.
   * @return This builder.
   * @throws IllegalArgumentException If the key cannot be parsed.
   */
  fun addListOfBoolean(
    key: String,
    defaultValue: List<Boolean>?,
    description: String?,
    validator: PropertyValidator<in List<Boolean>>?,
  ): SchemaBuilder = addList(Boolean::class.javaObjectType, "boolean", key, defaultValue, description, validator)

  /**
   * Add a list-of-maps property to the schema.
   *
   * @param key The configuration property key.
   * @param defaultValue A default value for the property or null if no default is provided.
   * @param description The description to associate with this property, or null if no documentation
   *     is provided.
   * @param validator A validator for the property, or null if no validator is provided.
   * @return This builder.
   * @throws IllegalArgumentException If the key cannot be parsed.
   */
  fun addListOfMap(
    key: String,
    defaultValue: List<Map<String, Any>>?,
    description: String?,
    validator: PropertyValidator<in List<Map<String, Any>>>?,
  ): SchemaBuilder = addList(Map::class.java, "map", key, defaultValue, description, validator)

  /**
   * Return the [Schema] constructed by this builder.
   *
   * @return A [Schema].
   */
  fun toSchema(): Schema =
    Schema(propertyDescriptions, propertyDefaults, propertyValidators, configurationValidators, subSections)

  private fun <T : Any> addScalar(
    clazz: Class<T>,
    typeName: String,
    key: String,
    defaultValue: T?,
    description: String?,
    validator: PropertyValidator<in T>?,
  ): SchemaBuilder {
    if (defaultValue != null) {
      addDefault(key, defaultValue)
    }
    if (description != null) {
      documentProperty(key, description)
    }
    validateProperty(
      key,
      PropertyValidator { canonicalKey, position, value ->
        if (value != null && !clazz.isInstance(value)) {
          return@PropertyValidator listOf(
            ConfigurationError(position, "Property at '$canonicalKey' requires a $typeName"),
          )
        }
        if (validator == null || (defaultValue != null && value == null)) {
          return@PropertyValidator emptyList()
        }
        validator.validate(canonicalKey, position, clazz.cast(value))
      },
    )
    return this
  }

  private fun <T : Any, U : Any> addList(
    innerClass: Class<U>,
    typeName: String,
    key: String,
    defaultValue: List<T>?,
    description: String?,
    validator: PropertyValidator<in List<T>>?,
  ): SchemaBuilder {
    if (defaultValue != null) {
      require((defaultValue as List<*>).none { it == null }) { "default value list contains null value(s)" }
      addDefault(key, defaultValue)
    }

    if (description != null) {
      documentProperty(key, description)
    }

    validateProperty(
      key,
      PropertyValidator { canonicalKey, position, value ->
        if (value != null && value !is List<*>) {
          return@PropertyValidator listOf(
            ConfigurationError(position, "Property at '$canonicalKey' requires a list of ${typeName}s"),
          )
        }

        if (value != null) {
          @Suppress("UNCHECKED_CAST")
          val objs = value as List<Any?>
          for (i in objs.indices) {
            val obj = objs[i]
            if (obj == null) {
              return@PropertyValidator listOf(
                ConfigurationError(position, "Value of property '$canonicalKey', index $i, is null"),
              )
            }
            if (!innerClass.isInstance(obj)) {
              return@PropertyValidator listOf(
                ConfigurationError(position, "Value of property '$canonicalKey', index $i, is not a $typeName"),
              )
            }
          }
        }

        if (validator == null || (defaultValue != null && value == null)) {
          return@PropertyValidator emptyList()
        }
        @Suppress("UNCHECKED_CAST")
        validator.validate(canonicalKey, position, value as List<T>?)
      },
    )

    return this
  }

  fun addSection(key: String, section: Schema): SchemaBuilder {
    subSections[key] = section
    return this
  }

  companion object {
    /**
     * Get a new builder for a schema.
     *
     * @return A new [SchemaBuilder].
     */
    @JvmStatic
    fun create(): SchemaBuilder = SchemaBuilder()
  }
}
