// Copyright The Tuweni Authors
// SPDX-License-Identifier: Apache-2.0
package org.apache.tuweni.toml

import org.apache.tuweni.toml.internal.TomlParser.BasicUnescapedContext
import org.apache.tuweni.toml.internal.TomlParser.EscapedContext
import org.apache.tuweni.toml.internal.TomlParser.LiteralBodyContext
import org.apache.tuweni.toml.internal.TomlParser.MlBasicUnescapedContext
import org.apache.tuweni.toml.internal.TomlParser.MlLiteralBodyContext
import org.apache.tuweni.toml.internal.TomlParserBaseVisitor

internal class QuotedStringVisitor : TomlParserBaseVisitor<StringBuilder>() {

  private val builder = StringBuilder()

  override fun visitLiteralBody(ctx: LiteralBodyContext): StringBuilder = builder.append(ctx.text)

  override fun visitMlLiteralBody(ctx: MlLiteralBodyContext): StringBuilder = builder.append(ctx.text)

  override fun visitBasicUnescaped(ctx: BasicUnescapedContext): StringBuilder = builder.append(ctx.text)

  override fun visitMlBasicUnescaped(ctx: MlBasicUnescapedContext): StringBuilder = builder.append(ctx.text)

  override fun visitEscaped(ctx: EscapedContext): StringBuilder {
    val text = ctx.text
    if (text.isEmpty()) {
      return builder
    }
    assert(text[0] == '\\')
    if (text.length == 1) {
      return builder.append('\\')
    }
    return when (text[1]) {
      '"' -> builder.append('"')
      '\\' -> builder.append('\\')
      'b' -> builder.append('\b')
      'f' -> builder.append('\u000C')
      'n' -> builder.append('\n')
      'r' -> builder.append('\r')
      't' -> builder.append('\t')
      'u' -> {
        assert(text.length == 6)
        builder.append(convertUnicodeEscape(text.substring(2), ctx))
      }
      'U' -> {
        assert(text.length == 10)
        builder.append(convertUnicodeEscape(text.substring(2), ctx))
      }
      else -> throw TomlParseError("Invalid escape sequence '$text'", TomlPosition(ctx))
    }
  }

  private fun convertUnicodeEscape(hexChars: String, ctx: EscapedContext): CharArray {
    return try {
      Character.toChars(hexChars.toInt(16))
    } catch (e: IllegalArgumentException) {
      throw TomlParseError("Invalid unicode escape sequence", TomlPosition(ctx))
    }
  }

  override fun aggregateResult(aggregate: StringBuilder?, nextResult: StringBuilder?): StringBuilder? =
    if (aggregate == null) null else nextResult

  override fun defaultResult(): StringBuilder = builder
}
