// Copyright The Tuweni Authors
// SPDX-License-Identifier: Apache-2.0
package org.apache.tuweni.toml

import org.antlr.v4.runtime.ParserRuleContext
import org.antlr.v4.runtime.tree.ErrorNode
import org.apache.tuweni.toml.internal.TomlParser.HourOffsetContext
import org.apache.tuweni.toml.internal.TomlParser.MinuteOffsetContext
import org.apache.tuweni.toml.internal.TomlParserBaseVisitor
import java.time.DateTimeException
import java.time.ZoneOffset

internal class ZoneOffsetVisitor : TomlParserBaseVisitor<ZoneOffset?>() {

  private var hours = 0
  private var minutes = 0

  override fun visitHourOffset(ctx: HourOffsetContext): ZoneOffset {
    val hours: Int = try {
      ctx.text.toInt()
    } catch (e: NumberFormatException) {
      throw TomlParseError("Invalid zone offset", TomlPosition(ctx), e)
    }
    if (hours < -18 || hours > 18) {
      throw TomlParseError("Invalid zone offset hours (valid range -18..+18)", TomlPosition(ctx))
    }
    val offset = toZoneOffset(hours, minutes, ctx, 0)
    this.hours = hours
    return offset
  }

  override fun visitMinuteOffset(ctx: MinuteOffsetContext): ZoneOffset {
    val minutes: Int = try {
      ctx.text.toInt()
    } catch (e: NumberFormatException) {
      throw TomlParseError("Invalid zone offset", TomlPosition(ctx), e)
    }
    if (minutes < 0 || minutes > 59) {
      throw TomlParseError("Invalid zone offset minutes (valid range 0..59)", TomlPosition(ctx))
    }
    val offset = toZoneOffset(hours, minutes, ctx, -4)
    this.minutes = minutes
    return offset
  }

  override fun visitErrorNode(node: ErrorNode): ZoneOffset? = null

  override fun aggregateResult(aggregate: ZoneOffset?, nextResult: ZoneOffset?): ZoneOffset? =
    if (aggregate == null) null else nextResult

  override fun defaultResult(): ZoneOffset =
    ZoneOffset.ofHoursMinutes(hours, if (hours < 0) -minutes else minutes)

  companion object {
    private fun toZoneOffset(
      hours: Int,
      minutes: Int,
      ctx: ParserRuleContext,
      offset: Int,
    ): ZoneOffset {
      return try {
        ZoneOffset.ofHoursMinutes(hours, if (hours < 0) -minutes else minutes)
      } catch (e: DateTimeException) {
        throw TomlParseError(
          "Invalid zone offset (valid range -18:00..+18:00)",
          TomlPosition(ctx, offset),
          e,
        )
      }
    }
  }
}
