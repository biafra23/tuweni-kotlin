// Copyright The Tuweni Authors
// SPDX-License-Identifier: Apache-2.0
package org.apache.tuweni.toml

import org.apache.tuweni.toml.internal.TomlParser.ArrayValueContext
import org.apache.tuweni.toml.internal.TomlParserBaseVisitor

internal class ArrayVisitor : TomlParserBaseVisitor<MutableTomlArray>() {

  private val array = MutableTomlArray(true)

  override fun visitArrayValue(ctx: ArrayValueContext): MutableTomlArray {
    val valContext = ctx.`val`()
    if (valContext != null) {
      val value: Any? = valContext.accept(ValueVisitor())
      if (value != null) {
        val position = TomlPosition(ctx)
        try {
          array.append(value, position)
        } catch (e: TomlInvalidTypeException) {
          throw TomlParseError(e.message ?: "", position)
        }
      }
    }
    return array
  }

  override fun aggregateResult(aggregate: MutableTomlArray?, nextResult: MutableTomlArray): MutableTomlArray? =
    if (aggregate == null) null else nextResult

  override fun defaultResult(): MutableTomlArray = array
}
