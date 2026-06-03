// Copyright The Tuweni Authors
// SPDX-License-Identifier: Apache-2.0
package org.apache.tuweni.config

import org.apache.tuweni.toml.Toml.joinKeyPath
import org.apache.tuweni.toml.Toml.parseDottedKey
import org.apache.tuweni.toml.TomlArray
import org.apache.tuweni.toml.TomlInvalidTypeException
import org.apache.tuweni.toml.TomlParseResult
import org.apache.tuweni.toml.TomlPosition
import org.apache.tuweni.toml.TomlTable

internal class TomlBackedConfiguration : Configuration {

  private val toml: TomlTable
  private val schema: Schema
  private val errors: List<ConfigurationError>

  constructor(toml: TomlParseResult, schema: Schema?) {
    val errors = ArrayList<ConfigurationError>()
    toml.errors().forEach { err ->
      errors.add(ConfigurationError(documentPosition(err.position()), err.message, err))
    }
    val effectiveSchema: Schema
    if (schema != null) {
      schema.validate(TomlBackedConfiguration(toml, null)).forEach { errors.add(it) }
      effectiveSchema = schema
    } else {
      effectiveSchema = Schema.EMPTY
    }
    this.toml = toml
    this.schema = effectiveSchema
    this.errors = errors
  }

  constructor(toml: TomlTable, schema: Schema?) {
    val errors = ArrayList<ConfigurationError>()
    val effectiveSchema: Schema
    if (schema != null) {
      schema.validate(TomlBackedConfiguration(toml, null)).forEach { errors.add(it) }
      effectiveSchema = schema
    } else {
      effectiveSchema = Schema.EMPTY
    }
    this.toml = toml
    this.schema = effectiveSchema
    this.errors = errors
  }

  override fun errors(): List<ConfigurationError> = errors

  override fun toToml(appendable: Appendable) {
    TomlSerializer(this, schema).writeTo(appendable)
  }

  override fun keySet(): Set<String> {
    val keys = HashSet<String>()
    keys.addAll(toml.dottedKeySet())
    keys.addAll(schema.defaultsKeySet())
    return keys
  }

  override fun keySet(prefix: String): Set<String> {
    val keys = HashSet<String>()
    keys.addAll(toml.dottedKeySet().filter { it.startsWith(prefix) })
    keys.addAll(schema.defaultsKeySet(prefix))
    return keys
  }

  override fun getConfigurationSection(name: String): Configuration {
    val table = toml.getTableOrEmpty(name)
    return TomlBackedConfiguration(table, schema.getSubSection(name))
  }

  override fun sections(prefix: String): Set<String> {
    val keys = HashSet<String>()
    val table = toml.getTable(prefix)
    if (table != null) {
      keys.addAll(table.keyPathSet().map { it[0] })
    }
    return keys
  }

  override fun contains(key: String): Boolean = toml.contains(key) || schema.hasDefault(key)

  override fun get(key: String): Any? {
    val obj = toml.get(key)
    if (obj != null) {
      return when (obj) {
        is TomlArray -> deepToList(obj)
        is TomlTable -> deepToMap(obj)
        else -> obj
      }
    }
    return schema.getDefault(key)
  }

  override fun inputPositionOf(key: String): DocumentPosition? {
    val position = toml.inputPositionOf(key) ?: return null
    return documentPosition(position)
  }

  private fun inputPositionOf(keyPath: List<String>): DocumentPosition? {
    val position = toml.inputPositionOf(keyPath) ?: return null
    return documentPosition(position)
  }

  override fun getString(key: String): String {
    val sectionKey = schema.getSubSectionPrefix(key)
    if (sectionKey == null) {
      return getValue(key, { toml.getString(it) }, schema::getDefaultString)
    }
    val section = schema.getSubSection(sectionKey)
    val subSectionKey = key.substring(sectionKey.length + 1)
    val table = toml.getTableOrEmpty(sectionKey)
    return getValue(subSectionKey, { table.getString(it) }, section::getDefaultString)
  }

  override fun getInteger(key: String): Int {
    val sectionKey = schema.getSubSectionPrefix(key)
    val section: Schema
    val table: TomlTable
    val effectiveKey: String
    if (sectionKey != null) {
      section = schema.getSubSection(sectionKey)
      effectiveKey = key.substring(sectionKey.length + 1)
      table = toml.getTableOrEmpty(sectionKey)
    } else {
      section = schema
      table = toml
      effectiveKey = key
    }

    return getValue(
      effectiveKey,
      { keyPath ->
        val longValue = table.getLong(keyPath)
        if (longValue != null && (longValue > Int.MAX_VALUE || longValue < Int.MIN_VALUE)) {
          throw InvalidConfigurationPropertyTypeException(
            inputPositionOf(keyPath),
            "Value of property '${joinKeyPath(keyPath)}' is too large for an integer",
          )
        }
        longValue?.toInt()
      },
      section::getDefaultInteger,
    )
  }

  override fun getLong(key: String): Long {
    val sectionKey = schema.getSubSectionPrefix(key)
    if (sectionKey == null) {
      return getValue(key, { toml.getLong(it) }, schema::getDefaultLong)
    }
    val section = schema.getSubSection(sectionKey)
    val subSectionKey = key.substring(sectionKey.length + 1)
    val table = toml.getTableOrEmpty(sectionKey)
    return getValue(subSectionKey, { table.getLong(it) }, section::getDefaultLong)
  }

  override fun getDouble(key: String): Double {
    val sectionKey = schema.getSubSectionPrefix(key)
    if (sectionKey == null) {
      return getValue(key, { toml.getDouble(it) }, schema::getDefaultDouble)
    }
    val section = schema.getSubSection(sectionKey)
    val subSectionKey = key.substring(sectionKey.length + 1)
    val table = toml.getTableOrEmpty(sectionKey)
    return getValue(subSectionKey, { table.getDouble(it) }, section::getDefaultDouble)
  }

  override fun getBoolean(key: String): Boolean {
    val sectionKey = schema.getSubSectionPrefix(key)
    if (sectionKey == null) {
      return getValue(key, { toml.getBoolean(it) }, schema::getDefaultBoolean)
    }
    val section = schema.getSubSection(sectionKey)
    val subSectionKey = key.substring(sectionKey.length + 1)
    val table = toml.getTableOrEmpty(sectionKey)
    return getValue(subSectionKey, { table.getBoolean(it) }, section::getDefaultBoolean)
  }

  override fun getMap(key: String): Map<String, Any> {
    val sectionKey = schema.getSubSectionPrefix(key)
    val section: Schema
    val table: TomlTable
    val effectiveKey: String
    if (sectionKey != null) {
      section = schema.getSubSection(sectionKey)
      effectiveKey = key.substring(sectionKey.length + 1)
      table = toml.getTableOrEmpty(sectionKey)
    } else {
      section = schema
      table = toml
      effectiveKey = key
    }

    return getValue(
      effectiveKey,
      { keyPath ->
        val map = table.getTable(keyPath)
        if (map == null) null else deepToMap(map)
      },
      section::getDefaultMap,
    )
  }

  override fun getList(key: String): List<Any> {
    val sectionKey = schema.getSubSectionPrefix(key)
    val section: Schema
    val table: TomlTable
    val effectiveKey: String
    if (sectionKey != null) {
      section = schema.getSubSection(sectionKey)
      effectiveKey = key.substring(sectionKey.length + 1)
      table = toml.getTableOrEmpty(sectionKey)
    } else {
      section = schema
      table = toml
      effectiveKey = key
    }

    return getValue(
      effectiveKey,
      { keyPath ->
        val array = table.getArray(keyPath)
        if (array == null) null else deepToList(array)
      },
      section::getDefaultList,
    )
  }

  override fun getListOfString(key: String): List<String> =
    getList(key, "strings", { it.containsStrings() }) { s -> s::getDefaultListOfString }

  override fun getListOfInteger(key: String): List<Int> {
    return getValue(
      key,
      { keyPath ->
        val array = toml.getArray(keyPath) ?: return@getValue null
        if (!array.containsLongs()) {
          throw InvalidConfigurationPropertyTypeException(
            inputPositionOf(keyPath),
            "List property '${joinKeyPath(keyPath)}' does not contain integers",
          )
        }
        @Suppress("UNCHECKED_CAST")
        val longList = array.toList() as List<Long>
        longList.mapIndexed { i, value ->
          if (value > Int.MAX_VALUE) {
            throw InvalidConfigurationPropertyTypeException(
              inputPositionOf(keyPath),
              "Value of property '${joinKeyPath(keyPath)}', index $i, is too large for an integer",
            )
          }
          value.toInt()
        }
      },
      schema::getDefaultListOfInteger,
    )
  }

  override fun getListOfLong(key: String): List<Long> =
    getList(key, "longs", { it.containsLongs() }) { s -> s::getDefaultListOfLong }

  override fun getListOfDouble(key: String): List<Double> =
    getList(key, "doubles", { it.containsDoubles() }) { s -> s::getDefaultListOfDouble }

  override fun getListOfBoolean(key: String): List<Boolean> =
    getList(key, "booleans", { it.containsBooleans() }) { s -> s::getDefaultListOfBoolean }

  override fun getListOfMap(key: String): List<Map<String, Any>> {
    val sectionKey = schema.getSubSectionPrefix(key)
    val section: Schema
    val table: TomlTable
    val effectiveKey: String
    if (sectionKey != null) {
      section = schema.getSubSection(sectionKey)
      effectiveKey = key.substring(sectionKey.length + 1)
      table = toml.getTableOrEmpty(sectionKey)
    } else {
      section = schema
      table = toml
      effectiveKey = key
    }

    return getValue(
      effectiveKey,
      { keyPath ->
        val array = table.getArray(keyPath) ?: return@getValue null
        if (!array.containsTables()) {
          throw InvalidConfigurationPropertyTypeException(
            inputPositionOf(keyPath),
            "List property '${joinKeyPath(keyPath)}' does not contain maps",
          )
        }
        @Suppress("UNCHECKED_CAST")
        deepToList(array) as List<Map<String, Any>>
      },
      section::getDefaultListOfMap,
    )
  }

  private fun documentPosition(position: TomlPosition): DocumentPosition =
    DocumentPosition.positionAt(position.line(), position.column())

  private fun <T : Any> getValue(
    key: String,
    tomlGet: (List<String>) -> T?,
    defaultGet: (String) -> T?,
  ): T {
    val keyPath = parseDottedKey(key)
    val value: T? = try {
      tomlGet(keyPath)
    } catch (e: TomlInvalidTypeException) {
      throw InvalidConfigurationPropertyTypeException(inputPositionOf(keyPath), e.message!!, e)
    }
    if (value != null) {
      return value
    }
    val canonicalKey = joinKeyPath(keyPath)
    return defaultGet(canonicalKey)
      ?: throw NoConfigurationPropertyException("No value for property '$canonicalKey'")
  }

  private fun <T> getList(
    key: String,
    typeName: String,
    tomlCheck: (TomlArray) -> Boolean,
    defaultGet: (Schema) -> (String) -> List<T>?,
  ): List<T> {
    val sectionKey = schema.getSubSectionPrefix(key)
    val section: Schema
    val table: TomlTable
    val effectiveKey: String
    if (sectionKey != null) {
      section = schema.getSubSection(sectionKey)
      effectiveKey = key.substring(sectionKey.length + 1)
      table = toml.getTableOrEmpty(sectionKey)
    } else {
      section = schema
      table = toml
      effectiveKey = key
    }
    val defaultGetFn = defaultGet(section)
    return getValue(
      effectiveKey,
      { keyPath ->
        val array = table.getArray(keyPath) ?: return@getValue null
        if (!tomlCheck(array)) {
          throw InvalidConfigurationPropertyTypeException(
            inputPositionOf(keyPath),
            "List property '${joinKeyPath(keyPath)}' does not contain $typeName",
          )
        }
        @Suppress("UNCHECKED_CAST")
        array.toList() as List<T>
      },
      defaultGetFn,
    )
  }

  companion object {
    private fun deepToList(array: TomlArray): List<Any> =
      array.toList().map { o ->
        when (o) {
          is TomlArray -> deepToList(o)
          is TomlTable -> deepToMap(o)
          else -> o
        }
      }

    private fun deepToMap(table: TomlTable): Map<String, Any> =
      table.toMap().mapValues { (_, o) ->
        when (o) {
          is TomlArray -> deepToList(o)
          is TomlTable -> deepToMap(o)
          else -> o
        }
      }
  }
}
