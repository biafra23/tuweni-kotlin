// Copyright The Tuweni Authors
// SPDX-License-Identifier: Apache-2.0
package org.apache.tuweni.toml

import org.apache.tuweni.toml.TomlPosition.Companion.positionAt
import java.util.stream.Collectors
import java.util.stream.Stream

class MutableTomlTable private constructor(implicitlyDefined: Boolean) : TomlTable {

  private class Element(val value: Any, val position: TomlPosition)

  private val properties: MutableMap<String, Element> = HashMap()
  private var implicitlyDefined: Boolean = implicitlyDefined

  constructor() : this(false)

  override fun size(): Int = properties.size

  override fun isEmpty(): Boolean = properties.isEmpty()

  override fun keySet(): Set<String> = properties.keys

  override fun keyPathSet(includeTables: Boolean): Set<List<String>> {
    return properties.entries.stream()
      .flatMap { entry ->
        val key = entry.key
        val basePath: List<String> = listOf(key)
        val element = entry.value
        if (element.value !is TomlTable) {
          Stream.of(basePath)
        } else {
          val subKeys: Stream<List<String>> = (element.value as TomlTable)
            .keyPathSet(includeTables).stream()
            .map { subPath ->
              val path: MutableList<String> = ArrayList(subPath.size + 1)
              path.add(key)
              path.addAll(subPath)
              path
            }
          if (includeTables) {
            Stream.concat(Stream.of(basePath), subKeys)
          } else {
            subKeys
          }
        }
      }
      .collect(Collectors.toSet())
  }

  override fun get(path: List<String>): Any? {
    if (path.isEmpty()) {
      return this
    }
    val element = getElement(path)
    return element?.value
  }

  override fun inputPositionOf(path: List<String>): TomlPosition? {
    if (path.isEmpty()) {
      return positionAt(1, 1)
    }
    val element = getElement(path)
    return element?.position
  }

  private fun getElement(path: List<String>): Element? {
    var table: MutableTomlTable = this
    val depth = path.size
    assert(depth > 0)
    for (i in 0 until (depth - 1)) {
      val element = table.properties[path[i]] ?: return null
      if (element.value is MutableTomlTable) {
        table = element.value
        continue
      }
      return null
    }
    return table.properties[path[depth - 1]]
  }

  override fun toMap(): Map<String, Any> {
    return properties.entries.stream()
      .collect(Collectors.toMap({ it.key }, { it.value.value }))
  }

  internal fun createTable(path: List<String>, position: TomlPosition): MutableTomlTable {
    if (path.isEmpty()) {
      return this
    }

    val depth = path.size
    val table = ensureTable(path.subList(0, depth - 1), position, true)

    val key = path[depth - 1]
    val element = table.properties[key]
    if (element == null) {
      val newTable = MutableTomlTable()
      table.properties[key] = Element(newTable, position)
      return newTable
    }
    if (element.value is MutableTomlTable) {
      val existing = element.value
      if (existing.implicitlyDefined) {
        existing.implicitlyDefined = false
        table.properties[key] = Element(existing, position)
        return existing
      }
    }
    val message = Toml.joinKeyPath(path) + " previously defined at " + element.position
    throw TomlParseError(message, position)
  }

  internal fun createArrayTable(path: List<String>, position: TomlPosition): MutableTomlTable {
    require(path.isNotEmpty()) { "empty path" }

    val depth = path.size
    val table = ensureTable(path.subList(0, depth - 1), position, true)

    val key = path[depth - 1]
    val element = table.properties.getOrPut(key) { Element(MutableTomlArray(), position) }
    if (element.value !is MutableTomlArray) {
      val message = Toml.joinKeyPath(path) +
        " is not an array (previously defined at " + element.position + ")"
      throw TomlParseError(message, position)
    }
    val array = element.value
    if (array.wasDefinedAsLiteral()) {
      val message = Toml.joinKeyPath(path) +
        " previously defined as a literal array at " + element.position
      throw TomlParseError(message, position)
    }
    val newTable = MutableTomlTable()
    array.append(newTable, position)
    return newTable
  }

  fun set(keyPath: String, value: Any, position: TomlPosition): MutableTomlTable {
    return set(Parser.parseDottedKey(keyPath), value, position)
  }

  fun set(path: List<String>, value: Any, position: TomlPosition): MutableTomlTable {
    val depth = path.size
    assert(depth > 0)
    var actualValue: Any = value
    if (actualValue is Int) {
      actualValue = actualValue.toLong()
    }
    assert(TomlType.typeFor(actualValue).isPresent) { "Unexpected value of type ${actualValue.javaClass}" }

    val table = ensureTable(path.subList(0, depth - 1), position, false)
    val prevElem = table.properties.putIfAbsent(path[depth - 1], Element(actualValue, position))
    if (prevElem != null) {
      val pathString = Toml.joinKeyPath(path)
      val message = "$pathString previously defined at ${prevElem.position}"
      throw TomlParseError(message, position)
    }
    return this
  }

  private fun ensureTable(
    path: List<String>,
    position: TomlPosition,
    followArrayTables: Boolean,
  ): MutableTomlTable {
    var table: MutableTomlTable = this
    val depth = path.size
    for (i in 0 until depth) {
      val element = table.properties.getOrPut(path[i]) { Element(MutableTomlTable(true), position) }
      if (element.value is MutableTomlTable) {
        table = element.value
        continue
      }
      if (followArrayTables && element.value is MutableTomlArray) {
        val array = element.value
        if (!array.wasDefinedAsLiteral() && !array.isEmpty() && array.containsTables()) {
          table = array.get(array.size() - 1) as MutableTomlTable
          continue
        }
      }
      val message = Toml.joinKeyPath(path.subList(0, i + 1)) +
        " is not a table (previously defined at " + element.position + ")"
      throw TomlParseError(message, position)
    }
    return table
  }

  companion object {
    @JvmField
    val EMPTY: TomlTable = MutableTomlTable(true)
  }
}
