// Copyright The Tuweni Authors
// SPDX-License-Identifier: Apache-2.0
package org.apache.tuweni.config

import org.apache.tuweni.config.Configuration.Companion.canonicalKey
import java.util.stream.Collectors

internal class EmptyConfiguration(schema: Schema?) : Configuration {

  private val schema: Schema = schema ?: Schema.EMPTY
  private val errors: List<ConfigurationError> =
    schema?.validate(EMPTY)?.collect(Collectors.toList()) ?: emptyList()

  override fun errors(): List<ConfigurationError> = errors

  override fun toToml(appendable: Appendable) {
    TomlSerializer(this, schema).writeTo(appendable)
  }

  override fun keySet(): Set<String> = schema.defaultsKeySet()

  override fun keySet(prefix: String): Set<String> = schema.defaultsKeySet(prefix)

  override fun sections(prefix: String): Set<String> = emptySet()

  override fun getConfigurationSection(name: String): Configuration = Configuration.empty()

  override fun contains(key: String): Boolean = schema.hasDefault(key)

  override fun get(key: String): Any? = schema.getDefault(canonicalKey(key))

  override fun inputPositionOf(key: String): DocumentPosition? = null

  override fun getString(key: String): String = getValue(key, schema::getDefaultString)

  override fun getInteger(key: String): Int = getValue(key, schema::getDefaultInteger)

  override fun getLong(key: String): Long = getValue(key, schema::getDefaultLong)

  override fun getDouble(key: String): Double = getValue(key, schema::getDefaultDouble)

  override fun getBoolean(key: String): Boolean = getValue(key, schema::getDefaultBoolean)

  override fun getMap(key: String): Map<String, Any> = getValue(key, schema::getDefaultMap)

  override fun getList(key: String): List<Any> = getValue(key, schema::getDefaultList)

  override fun getListOfString(key: String): List<String> = getValue(key, schema::getDefaultListOfString)

  override fun getListOfInteger(key: String): List<Int> = getValue(key, schema::getDefaultListOfInteger)

  override fun getListOfLong(key: String): List<Long> = getValue(key, schema::getDefaultListOfLong)

  override fun getListOfDouble(key: String): List<Double> = getValue(key, schema::getDefaultListOfDouble)

  override fun getListOfBoolean(key: String): List<Boolean> = getValue(key, schema::getDefaultListOfBoolean)

  override fun getListOfMap(key: String): List<Map<String, Any>> = getValue(key, schema::getDefaultListOfMap)

  private fun <T> getValue(key: String, defaultGet: (String) -> T?): T {
    val canonicalKey = canonicalKey(key)
    return defaultGet(canonicalKey)
      ?: throw NoConfigurationPropertyException("No value for property '$canonicalKey'")
  }

  companion object {
    val EMPTY: Configuration = EmptyConfiguration(null)
  }
}
