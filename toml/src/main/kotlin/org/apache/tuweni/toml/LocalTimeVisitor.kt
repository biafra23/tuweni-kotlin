// Copyright The Tuweni Authors
// SPDX-License-Identifier: Apache-2.0
package org.apache.tuweni.toml

import org.antlr.v4.runtime.tree.ErrorNode
import org.apache.tuweni.toml.internal.TomlParser.HourContext
import org.apache.tuweni.toml.internal.TomlParser.MinuteContext
import org.apache.tuweni.toml.internal.TomlParser.SecondContext
import org.apache.tuweni.toml.internal.TomlParser.SecondFractionContext
import org.apache.tuweni.toml.internal.TomlParserBaseVisitor
import java.time.LocalTime

internal class LocalTimeVisitor : TomlParserBaseVisitor<LocalTime?>() {

  private var time: LocalTime = LocalTime.MIN

  override fun visitHour(ctx: HourContext): LocalTime {
    val text = ctx.text
    if (text.length != 2) {
      throw TomlParseError("Invalid hour (valid range 00..23)", TomlPosition(ctx))
    }
    val hour: Int = try {
      text.toInt()
    } catch (e: NumberFormatException) {
      throw TomlParseError("Invalid hour", TomlPosition(ctx), e)
    }
    if (hour < 0 || hour > 23) {
      throw TomlParseError("Invalid hour (valid range 00..23)", TomlPosition(ctx))
    }
    time = time.withHour(hour)
    return time
  }

  override fun visitMinute(ctx: MinuteContext): LocalTime {
    val text = ctx.text
    if (text.length != 2) {
      throw TomlParseError("Invalid minutes (valid range 00..59)", TomlPosition(ctx))
    }
    val minute: Int = try {
      text.toInt()
    } catch (e: NumberFormatException) {
      throw TomlParseError("Invalid minutes", TomlPosition(ctx), e)
    }
    if (minute < 0 || minute > 59) {
      throw TomlParseError("Invalid minutes (valid range 00..59)", TomlPosition(ctx))
    }
    time = time.withMinute(minute)
    return time
  }

  override fun visitSecond(ctx: SecondContext): LocalTime {
    val text = ctx.text
    if (text.length != 2) {
      throw TomlParseError("Invalid seconds (valid range 00..59)", TomlPosition(ctx))
    }
    val second: Int = try {
      text.toInt()
    } catch (e: NumberFormatException) {
      throw TomlParseError("Invalid seconds", TomlPosition(ctx), e)
    }
    if (second < 0 || second > 59) {
      throw TomlParseError("Invalid seconds (valid range 00..59)", TomlPosition(ctx))
    }
    time = time.withSecond(second)
    return time
  }

  override fun visitSecondFraction(ctx: SecondFractionContext): LocalTime {
    var text = ctx.text
    if (text.isEmpty() || text.length > 9) {
      throw TomlParseError("Invalid nanoseconds (valid range 0..999999999)", TomlPosition(ctx))
    }
    if (text.length < 9) {
      text = text + "000000000".substring(text.length)
    }
    val nano: Int = try {
      text.toInt()
    } catch (e: NumberFormatException) {
      throw TomlParseError("Invalid nanoseconds", TomlPosition(ctx), e)
    }
    time = time.withNano(nano)
    return time
  }

  override fun visitErrorNode(node: ErrorNode): LocalTime? = null

  override fun aggregateResult(aggregate: LocalTime?, nextResult: LocalTime?): LocalTime? =
    if (aggregate == null) null else nextResult

  override fun defaultResult(): LocalTime = time
}
