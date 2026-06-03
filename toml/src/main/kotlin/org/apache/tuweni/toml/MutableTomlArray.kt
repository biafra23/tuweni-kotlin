// Copyright The Tuweni Authors
// SPDX-License-Identifier: Apache-2.0
package org.apache.tuweni.toml

import java.util.stream.Collectors

class MutableTomlArray @JvmOverloads internal constructor(private val definedAsLiteral: Boolean = false) : TomlArray {

  private class Element(val value: Any, val position: TomlPosition)

  private val elements: MutableList<Element> = ArrayList()
  private var type: TomlType? = null

  internal fun wasDefinedAsLiteral(): Boolean = definedAsLiteral

  override fun size(): Int = elements.size

  override fun isEmpty(): Boolean = type == null

  override fun containsStrings(): Boolean = type == null || type == TomlType.STRING

  override fun containsLongs(): Boolean = type == null || type == TomlType.INTEGER

  override fun containsDoubles(): Boolean = type == null || type == TomlType.FLOAT

  override fun containsBooleans(): Boolean = type == null || type == TomlType.BOOLEAN

  override fun containsOffsetDateTimes(): Boolean = type == null || type == TomlType.OFFSET_DATE_TIME

  override fun containsLocalDateTimes(): Boolean = type == null || type == TomlType.LOCAL_DATE_TIME

  override fun containsLocalDates(): Boolean = type == null || type == TomlType.LOCAL_DATE

  override fun containsLocalTimes(): Boolean = type == null || type == TomlType.LOCAL_TIME

  override fun containsArrays(): Boolean = type == null || type == TomlType.ARRAY

  override fun containsTables(): Boolean = type == null || type == TomlType.TABLE

  override fun get(index: Int): Any = elements[index].value

  override fun inputPositionOf(index: Int): TomlPosition = elements[index].position

  fun append(value: Any, position: TomlPosition): MutableTomlArray {
    var actualValue: Any = value
    if (actualValue is Int) {
      actualValue = actualValue.toLong()
    }

    val origType = type
    val valueType = TomlType.typeFor(actualValue)
    require(valueType.isPresent) { "Unsupported type ${actualValue.javaClass.simpleName}" }
    if (type != null) {
      if (valueType.get() != type) {
        throw TomlInvalidTypeException(
          "Cannot add a " + TomlType.typeNameFor(actualValue) +
            " to an array containing " + type!!.typeName() + "s",
        )
      }
    } else {
      type = valueType.get()
    }

    try {
      elements.add(Element(actualValue, position))
    } catch (e: Throwable) {
      type = origType
      throw e
    }
    return this
  }

  override fun toList(): List<Any> = elements.stream().map { it.value }.collect(Collectors.toList())

  companion object {
    @JvmField
    val EMPTY: TomlArray = MutableTomlArray(true)
  }
}
