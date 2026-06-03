// Copyright The Tuweni Authors
// SPDX-License-Identifier: Apache-2.0
package org.apache.tuweni.toml

import org.apache.tuweni.toml.internal.TomlParser.ArrayTableContext
import org.apache.tuweni.toml.internal.TomlParser.KeyvalContext
import org.apache.tuweni.toml.internal.TomlParser.StandardTableContext
import org.apache.tuweni.toml.internal.TomlParserBaseVisitor

internal class LineVisitor(
  private val errorReporter: ErrorReporter,
  private val version: TomlVersion,
) : TomlParserBaseVisitor<MutableTomlTable>() {

  private val table = MutableTomlTable()
  private var currentTable: MutableTomlTable = table

  override fun visitKeyval(ctx: KeyvalContext): MutableTomlTable {
    val keyContext = ctx.key()
    val valContext = ctx.`val`()
    if (keyContext == null || valContext == null) {
      return table
    }
    try {
      val path: List<String>? = keyContext.accept(KeyVisitor())
      if (path == null || path.isEmpty()) {
        return table
      }
      // TOML 0.4.0 doesn't support dotted keys
      if (!version.after(TomlVersion.V0_4_0) && path.size > 1) {
        throw TomlParseError("Dotted keys are not supported", TomlPosition(keyContext))
      }
      val value: Any? = valContext.accept(ValueVisitor())
      if (value != null) {
        currentTable.set(path, value, TomlPosition(ctx))
      }
      return table
    } catch (e: TomlParseError) {
      errorReporter.reportError(e)
      return table
    }
  }

  override fun visitStandardTable(ctx: StandardTableContext): MutableTomlTable {
    val keyContext = ctx.key()
    if (keyContext == null) {
      errorReporter.reportError(TomlParseError("Empty table key", TomlPosition(ctx)))
      return table
    }
    val path: List<String>? = keyContext.accept(KeyVisitor())
    if (path == null) {
      return table
    }
    try {
      currentTable = table.createTable(path, TomlPosition(ctx))
    } catch (e: TomlParseError) {
      errorReporter.reportError(e)
    }
    return table
  }

  override fun visitArrayTable(ctx: ArrayTableContext): MutableTomlTable {
    val keyContext = ctx.key()
    if (keyContext == null) {
      errorReporter.reportError(TomlParseError("Empty table key", TomlPosition(ctx)))
      return table
    }
    val path: List<String>? = keyContext.accept(KeyVisitor())
    if (path == null) {
      return table
    }
    try {
      currentTable = table.createArrayTable(path, TomlPosition(ctx))
    } catch (e: TomlParseError) {
      errorReporter.reportError(e)
    }
    return table
  }

  override fun aggregateResult(aggregate: MutableTomlTable?, nextResult: MutableTomlTable): MutableTomlTable? =
    if (aggregate == null) null else nextResult

  override fun defaultResult(): MutableTomlTable = table
}
