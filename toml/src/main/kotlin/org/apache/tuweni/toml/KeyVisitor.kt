// Copyright The Tuweni Authors
// SPDX-License-Identifier: Apache-2.0
package org.apache.tuweni.toml

import org.apache.tuweni.toml.internal.TomlParser.QuotedKeyContext
import org.apache.tuweni.toml.internal.TomlParser.UnquotedKeyContext
import org.apache.tuweni.toml.internal.TomlParserBaseVisitor

internal class KeyVisitor : TomlParserBaseVisitor<List<String>>() {

  private val keys: MutableList<String> = ArrayList()

  override fun visitUnquotedKey(ctx: UnquotedKeyContext): List<String> {
    keys.add(ctx.text)
    return keys
  }

  override fun visitQuotedKey(ctx: QuotedKeyContext): List<String> {
    val builder: StringBuilder = ctx.accept(QuotedStringVisitor())
    keys.add(builder.toString())
    return keys
  }

  override fun aggregateResult(aggregate: List<String>?, nextResult: List<String>?): List<String>? =
    if (aggregate == null) null else nextResult

  override fun defaultResult(): List<String> = keys
}
