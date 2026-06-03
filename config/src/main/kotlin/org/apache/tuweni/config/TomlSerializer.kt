// Copyright The Tuweni Authors
// SPDX-License-Identifier: Apache-2.0
package org.apache.tuweni.config

import org.apache.tuweni.config.Configuration.Companion.canonicalKey
import org.apache.tuweni.toml.Toml

internal class TomlSerializer(
  private val configuration: Configuration,
  private val schema: Schema,
) {
  // tableKey -> configKey
  private val tableMap: Map<String, MutableList<String>>

  // configKey -> leafName
  private val keyMap: Map<String, String>

  init {
    val tableMap = HashMap<String, MutableList<String>>()
    val keyMap = HashMap<String, String>()

    configuration.keySet().forEach { configKey ->
      val keyPath: List<String> = try {
        Toml.parseDottedKey(configKey)
      } catch (e: IllegalArgumentException) {
        throw IllegalStateException("Configuration key '$configKey' is not valid in TOML")
      }
      val tableKey = Toml.joinKeyPath(keyPath.subList(0, keyPath.size - 1))
      tableMap.getOrPut(tableKey) { ArrayList() }.add(configKey)
      keyMap[configKey] = keyPath[keyPath.size - 1]
    }

    this.tableMap = tableMap
    this.keyMap = keyMap
  }

  fun writeTo(appendable: Appendable) {
    val tableKeys = tableMap.keys.sorted()
    val iterator = tableKeys.iterator()
    while (iterator.hasNext()) {
      val tableKey = iterator.next()
      if (tableKey.isNotEmpty()) {
        writeDocumentation(tableKey, appendable)
        appendable.append('[')
        appendable.append(tableKey)
        appendable.append(']')
        appendable.append(System.lineSeparator())
      }

      val configKeys = tableMap[tableKey]!!
      configKeys.sort()
      for (configKey in configKeys) {
        val leafName = keyMap[configKey]!!
        var obj: Any = configuration.get(configKey)
          ?: throw IllegalStateException("Configuration key '$configKey' was unexpectedly null")
        var defaultValue: Any? = schema.getDefault(configKey)
        if (obj is Int) {
          obj = obj.toLong()
        }
        if (defaultValue is Int) {
          defaultValue = defaultValue.toLong()
        }

        writeDocumentation(configKey, appendable)

        val leafKey = Toml.joinKeyPath(listOf(leafName))
        if (defaultValue != null) {
          appendable.append('#')
          appendable.append(leafKey)
          appendable.append(" = ")
          writeValue(defaultValue, appendable)
          appendable.append(System.lineSeparator())
        }
        if (obj != defaultValue) {
          appendable.append(leafKey)
          appendable.append(" = ")
          writeValue(obj, appendable)
          appendable.append(System.lineSeparator())
        }
      }

      if (iterator.hasNext()) {
        appendable.append(System.lineSeparator())
      }
    }
  }

  private fun writeValue(obj: Any, appendable: Appendable) {
    when (obj) {
      is String -> {
        appendable.append('\"')
        appendable.append(Toml.tomlEscape(obj))
        appendable.append('\"')
      }
      is List<*> -> {
        @Suppress("UNCHECKED_CAST")
        writeList(obj as List<Any>, appendable)
      }
      is Map<*, *> -> {
        @Suppress("UNCHECKED_CAST")
        writeMap(obj as Map<String, Any>, appendable)
      }
      else -> appendable.append(obj.toString())
    }
  }

  private fun writeList(list: List<Any?>, appendable: Appendable) {
    appendable.append('[')
    val iterator = list.iterator()
    while (iterator.hasNext()) {
      val obj = iterator.next() ?: throw IllegalStateException("Unexpected null in list property")
      writeValue(obj, appendable)
      if (iterator.hasNext()) {
        appendable.append(", ")
      }
    }
    appendable.append(']')
  }

  private fun writeMap(map: Map<String, Any?>, appendable: Appendable) {
    appendable.append('{')
    val iterator = map.keys.sorted().iterator()
    while (iterator.hasNext()) {
      val key = iterator.next()
      val obj = map[key] ?: throw IllegalStateException("Unexpected null in map property")

      appendable.append(Toml.joinKeyPath(listOf(key)))
      appendable.append(" = ")
      writeValue(obj, appendable)
      if (iterator.hasNext()) {
        appendable.append(", ")
      }
    }
    appendable.append('}')
  }

  private fun writeDocumentation(key: String, appendable: Appendable) {
    val description = schema.description(canonicalKey(key)) ?: return
    for (line in description.split(LINE_SPLITTER.toRegex())) {
      appendable.append("## ")
      appendable.append(line)
      appendable.append(System.lineSeparator())
    }
  }

  companion object {
    private const val LINE_SPLITTER = "\\r?\\n"
  }
}
