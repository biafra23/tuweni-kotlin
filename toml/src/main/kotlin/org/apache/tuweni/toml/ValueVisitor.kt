// Copyright The Tuweni Authors
// SPDX-License-Identifier: Apache-2.0
package org.apache.tuweni.toml

import org.antlr.v4.runtime.ParserRuleContext
import org.apache.tuweni.toml.internal.TomlParser.ArrayContext
import org.apache.tuweni.toml.internal.TomlParser.BinIntContext
import org.apache.tuweni.toml.internal.TomlParser.DecIntContext
import org.apache.tuweni.toml.internal.TomlParser.FalseBoolContext
import org.apache.tuweni.toml.internal.TomlParser.HexIntContext
import org.apache.tuweni.toml.internal.TomlParser.InlineTableContext
import org.apache.tuweni.toml.internal.TomlParser.LocalDateContext
import org.apache.tuweni.toml.internal.TomlParser.LocalDateTimeContext
import org.apache.tuweni.toml.internal.TomlParser.LocalTimeContext
import org.apache.tuweni.toml.internal.TomlParser.OctIntContext
import org.apache.tuweni.toml.internal.TomlParser.OffsetDateTimeContext
import org.apache.tuweni.toml.internal.TomlParser.RegularFloatContext
import org.apache.tuweni.toml.internal.TomlParser.RegularFloatInfContext
import org.apache.tuweni.toml.internal.TomlParser.RegularFloatNaNContext
import org.apache.tuweni.toml.internal.TomlParser.StringContext
import org.apache.tuweni.toml.internal.TomlParser.TrueBoolContext
import org.apache.tuweni.toml.internal.TomlParserBaseVisitor
import java.time.LocalDateTime
import java.time.OffsetDateTime
import java.util.regex.Pattern

internal class ValueVisitor : TomlParserBaseVisitor<Any?>() {

  override fun visitString(ctx: StringContext): Any {
    return ctx.accept(QuotedStringVisitor()).toString()
  }

  override fun visitDecInt(ctx: DecIntContext): Any =
    toLong(ctx.text.replace("_", ""), 10, ctx)

  override fun visitHexInt(ctx: HexIntContext): Any =
    toLong(ctx.text.substring(2).replace("_", ""), 16, ctx)

  override fun visitOctInt(ctx: OctIntContext): Any =
    toLong(ctx.text.substring(2).replace("_", ""), 8, ctx)

  override fun visitBinInt(ctx: BinIntContext): Any =
    toLong(ctx.text.substring(2).replace("_", ""), 2, ctx)

  private fun toLong(s: String, radix: Int, ctx: ParserRuleContext): Long {
    return try {
      java.lang.Long.valueOf(s, radix)
    } catch (e: NumberFormatException) {
      throw TomlParseError("Integer is too large", TomlPosition(ctx))
    }
  }

  override fun visitRegularFloat(ctx: RegularFloatContext): Any =
    toDouble(ctx.text.replace("_", ""), ctx)

  override fun visitRegularFloatInf(ctx: RegularFloatInfContext): Any =
    if (ctx.text.startsWith("-")) Double.NEGATIVE_INFINITY else Double.POSITIVE_INFINITY

  override fun visitRegularFloatNaN(ctx: RegularFloatNaNContext): Any = Double.NaN

  private fun toDouble(s: String, ctx: ParserRuleContext): Double {
    return try {
      val value = java.lang.Double.valueOf(s)
      if (value == Double.POSITIVE_INFINITY || value == Double.NEGATIVE_INFINITY) {
        throw TomlParseError("Float is too large", TomlPosition(ctx))
      }
      if (value == 0.0 && !zeroFloat.matcher(s).matches()) {
        throw TomlParseError("Float is too small", TomlPosition(ctx))
      }
      value
    } catch (e: NumberFormatException) {
      throw TomlParseError("Invalid floating point number: ${e.message}", TomlPosition(ctx))
    }
  }

  override fun visitTrueBool(ctx: TrueBoolContext): Any = java.lang.Boolean.TRUE

  override fun visitFalseBool(ctx: FalseBoolContext): Any = java.lang.Boolean.FALSE

  override fun visitOffsetDateTime(ctx: OffsetDateTimeContext): Any {
    val date = ctx.date().accept(LocalDateVisitor())
    val time = ctx.time().accept(LocalTimeVisitor())
    val offset = ctx.timeOffset().accept(ZoneOffsetVisitor())
    return OffsetDateTime.of(date, time, offset)
  }

  override fun visitLocalDateTime(ctx: LocalDateTimeContext): Any {
    val date = ctx.date().accept(LocalDateVisitor())
    val time = ctx.time().accept(LocalTimeVisitor())
    return LocalDateTime.of(date, time)
  }

  override fun visitLocalDate(ctx: LocalDateContext): Any? = ctx.date().accept(LocalDateVisitor())

  override fun visitLocalTime(ctx: LocalTimeContext): Any? = ctx.time().accept(LocalTimeVisitor())

  override fun visitArray(ctx: ArrayContext): Any {
    val valuesContext = ctx.arrayValues() ?: return MutableTomlArray.EMPTY
    return valuesContext.accept(ArrayVisitor())
  }

  override fun visitInlineTable(ctx: InlineTableContext): Any {
    val valuesContext = ctx.inlineTableValues() ?: return MutableTomlTable.EMPTY
    return valuesContext.accept(InlineTableVisitor())
  }

  override fun aggregateResult(aggregate: Any?, nextResult: Any?): Any? = nextResult

  override fun defaultResult(): Any? = null

  companion object {
    private val zeroFloat: Pattern = Pattern.compile("[+-]?0+(\\.[+-]?0*)?([eE].*)?")
  }
}
