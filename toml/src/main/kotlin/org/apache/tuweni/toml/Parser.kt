// Copyright The Tuweni Authors
// SPDX-License-Identifier: Apache-2.0
package org.apache.tuweni.toml

import org.antlr.v4.runtime.CharStream
import org.antlr.v4.runtime.CharStreams
import org.antlr.v4.runtime.CommonTokenStream
import org.apache.tuweni.toml.internal.TomlLexer
import org.apache.tuweni.toml.internal.TomlParser

internal object Parser {

  @JvmStatic
  fun parse(stream: CharStream, version: TomlVersion): TomlParseResult {
    val lexer = TomlLexer(stream)
    val parser = TomlParser(CommonTokenStream(lexer))
    parser.removeErrorListeners()
    val errorListener = AccumulatingErrorListener()
    parser.addErrorListener(errorListener)
    val tree = parser.toml()
    val table: TomlTable = tree.accept(LineVisitor(errorListener, version))

    return object : TomlParseResult {
      override fun size(): Int = table.size()
      override fun isEmpty(): Boolean = table.isEmpty()
      override fun keySet(): Set<String> = table.keySet()
      override fun keyPathSet(includeTables: Boolean): Set<List<String>> = table.keyPathSet(includeTables)
      override fun get(path: List<String>): Any? = table.get(path)
      override fun inputPositionOf(path: List<String>): TomlPosition? = table.inputPositionOf(path)
      override fun toMap(): Map<String, Any> = table.toMap()
      override fun errors(): List<TomlParseError> = errorListener.errors()
    }
  }

  @JvmStatic
  fun parseDottedKey(dottedKey: String): List<String> {
    val lexer = TomlLexer(CharStreams.fromString(dottedKey))
    lexer.mode(TomlLexer.KeyMode)
    val parser = TomlParser(CommonTokenStream(lexer))
    parser.removeErrorListeners()
    val errorListener = AccumulatingErrorListener()
    parser.addErrorListener(errorListener)
    val keyList: List<String> = parser.tomlKey().accept(KeyVisitor())
    val errors = errorListener.errors()
    if (errors.isNotEmpty()) {
      val e = errors[0]
      throw IllegalArgumentException("Invalid key: ${e.message}", e)
    }
    return keyList
  }
}
