// Copyright The Tuweni Authors
// SPDX-License-Identifier: Apache-2.0
package org.apache.tuweni.toml

import java.io.IOException

internal object JsonSerializer {

  @JvmStatic
  @Throws(IOException::class)
  fun toJson(table: TomlTable, appendable: Appendable) {
    toJson(table, appendable, 0)
    appendable.append(System.lineSeparator())
  }

  @Throws(IOException::class)
  private fun toJson(table: TomlTable, appendable: Appendable, indent: Int) {
    if (table.isEmpty()) {
      appendable.append("{}")
      return
    }
    appendLine(appendable, "{")
    val iterator = table.keySet().stream().sorted().iterator()
    while (iterator.hasNext()) {
      val key = iterator.next()
      append(appendable, indent + 2, "\"" + escape(key) + "\" : ")
      val value = table.get(listOf(key))!!
      appendTomlValue(value, appendable, indent)
      if (iterator.hasNext()) {
        appendable.append(",")
        appendable.append(System.lineSeparator())
      }
    }
    appendable.append(System.lineSeparator())
    append(appendable, indent, "}")
  }

  @JvmStatic
  @Throws(IOException::class)
  fun toJson(array: TomlArray, appendable: Appendable) {
    toJson(array, appendable, 0)
    appendable.append(System.lineSeparator())
  }

  @Throws(IOException::class)
  private fun toJson(array: TomlArray, appendable: Appendable, indent: Int) {
    if (array.isEmpty()) {
      appendable.append("[]")
      return
    }
    if (array.containsTables()) {
      append(appendable, 0, "[")
      val iterator = array.toList().iterator()
      while (iterator.hasNext()) {
        toJson(iterator.next() as TomlTable, appendable, indent)
        if (iterator.hasNext()) {
          appendable.append(",")
        }
      }
      append(appendable, 0, "]")
    } else {
      appendLine(appendable, "[")
      val iterator = array.toList().iterator()
      while (iterator.hasNext()) {
        indentLine(appendable, indent + 2)
        appendTomlValue(iterator.next(), appendable, indent)
        if (iterator.hasNext()) {
          appendable.append(",")
          appendable.append(System.lineSeparator())
        }
      }
      appendable.append(System.lineSeparator())
      append(appendable, indent, "]")
    }
  }

  @Throws(IOException::class)
  private fun appendTomlValue(value: Any, appendable: Appendable, indent: Int) {
    val tomlType = TomlType.typeFor(value)
    assert(tomlType.isPresent)
    when (tomlType.get()) {
      TomlType.STRING -> append(appendable, 0, "\"" + escape(value as String) + "\"")
      TomlType.INTEGER, TomlType.FLOAT -> append(appendable, 0, value.toString())
      TomlType.BOOLEAN -> append(appendable, 0, if (value as Boolean) "true" else "false")
      TomlType.OFFSET_DATE_TIME, TomlType.LOCAL_DATE_TIME, TomlType.LOCAL_DATE, TomlType.LOCAL_TIME ->
        append(appendable, 0, "\"" + value.toString() + "\"")
      TomlType.ARRAY -> toJson(value as TomlArray, appendable, indent + 2)
      TomlType.TABLE -> toJson(value as TomlTable, appendable, indent + 2)
    }
  }

  @Throws(IOException::class)
  private fun append(appendable: Appendable, indent: Int, line: String) {
    indentLine(appendable, indent)
    appendable.append(line)
  }

  @Throws(IOException::class)
  private fun appendLine(appendable: Appendable, line: String) {
    appendable.append(line)
    appendable.append(System.lineSeparator())
  }

  @Throws(IOException::class)
  private fun indentLine(appendable: Appendable, indent: Int) {
    for (i in 0 until indent) {
      appendable.append(' ')
    }
  }

  private fun escape(text: String): StringBuilder {
    val out = StringBuilder(text.length)
    var i = 0
    while (i < text.length) {
      val ch = text[i]
      if (ch == '"') {
        out.append("\\\"")
        i++
        continue
      }
      if (ch.code >= 0x20) {
        out.append(ch)
        i++
        continue
      }
      when (ch) {
        '\t' -> out.append("\\t")
        '\b' -> out.append("\\b")
        '\n' -> out.append("\\n")
        '\r' -> out.append("\\r")
        '\u000C' -> out.append("\\f")
        else -> out.append("\\u").append(String.format("%04x", text.codePointAt(i)))
      }
      i++
    }
    return out
  }
}
