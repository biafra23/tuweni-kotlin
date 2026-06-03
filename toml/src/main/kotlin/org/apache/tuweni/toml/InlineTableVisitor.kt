// Copyright The Tuweni Authors
// SPDX-License-Identifier: Apache-2.0
package org.apache.tuweni.toml

import org.apache.tuweni.toml.internal.TomlParser.KeyvalContext
import org.apache.tuweni.toml.internal.TomlParserBaseVisitor

internal class InlineTableVisitor : TomlParserBaseVisitor<MutableTomlTable>() {

  private val table = MutableTomlTable()

  override fun visitKeyval(ctx: KeyvalContext): MutableTomlTable {
    val keyContext = ctx.key()
    val valContext = ctx.`val`()
    if (keyContext != null && valContext != null) {
      val path: List<String>? = keyContext.accept(KeyVisitor())
      if (path != null && path.isNotEmpty()) {
        val value: Any? = valContext.accept(ValueVisitor())
        if (value != null) {
          table.set(path, value, TomlPosition(ctx))
        }
      }
    }
    return table
  }

  override fun aggregateResult(aggregate: MutableTomlTable?, nextResult: MutableTomlTable): MutableTomlTable = table

  override fun defaultResult(): MutableTomlTable = table
}
