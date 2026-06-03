// Copyright The Tuweni Authors
// SPDX-License-Identifier: Apache-2.0
package org.apache.tuweni.toml

import org.antlr.v4.runtime.tree.ErrorNode
import org.apache.tuweni.toml.internal.TomlParser.DayContext
import org.apache.tuweni.toml.internal.TomlParser.MonthContext
import org.apache.tuweni.toml.internal.TomlParser.YearContext
import org.apache.tuweni.toml.internal.TomlParserBaseVisitor
import java.time.DateTimeException
import java.time.LocalDate

internal class LocalDateVisitor : TomlParserBaseVisitor<LocalDate?>() {

  private var date: LocalDate = INITIAL

  override fun visitYear(ctx: YearContext): LocalDate {
    val text = ctx.text
    if (text.length != 4) {
      throw TomlParseError("Invalid year (valid range 0000..9999)", TomlPosition(ctx))
    }
    val year: Int = try {
      text.toInt()
    } catch (e: NumberFormatException) {
      throw TomlParseError("Invalid year", TomlPosition(ctx), e)
    }
    date = date.withYear(year)
    return date
  }

  override fun visitMonth(ctx: MonthContext): LocalDate {
    val text = ctx.text
    if (text.length != 2) {
      throw TomlParseError("Invalid month (valid range 01..12)", TomlPosition(ctx))
    }
    val month: Int = try {
      text.toInt()
    } catch (e: NumberFormatException) {
      throw TomlParseError("Invalid month", TomlPosition(ctx), e)
    }
    if (month < 1 || month > 12) {
      throw TomlParseError("Invalid month (valid range 01..12)", TomlPosition(ctx))
    }
    date = date.withMonth(month)
    return date
  }

  override fun visitDay(ctx: DayContext): LocalDate {
    val text = ctx.text
    if (text.length != 2) {
      throw TomlParseError("Invalid day (valid range 01..28/31)", TomlPosition(ctx))
    }
    val day: Int = try {
      text.toInt()
    } catch (e: NumberFormatException) {
      throw TomlParseError("Invalid day", TomlPosition(ctx), e)
    }
    if (day < 1 || day > 31) {
      throw TomlParseError("Invalid day (valid range 01..28/31)", TomlPosition(ctx))
    }
    try {
      date = date.withDayOfMonth(day)
    } catch (e: DateTimeException) {
      throw TomlParseError(e.message ?: "Invalid day", TomlPosition(ctx), e)
    }
    return date
  }

  override fun visitErrorNode(node: ErrorNode): LocalDate? = null

  override fun aggregateResult(aggregate: LocalDate?, nextResult: LocalDate?): LocalDate? =
    if (aggregate == null) null else nextResult

  override fun defaultResult(): LocalDate = date

  companion object {
    private val INITIAL: LocalDate = LocalDate.parse("1900-01-01")
  }
}
