// Copyright The Tuweni Authors
// SPDX-License-Identifier: Apache-2.0
package org.apache.tuweni.toml

import org.antlr.v4.runtime.ParserRuleContext

/** A position in an input document. */
class TomlPosition private constructor(private val line: Int, private val column: Int) {

  internal constructor(ctx: ParserRuleContext) : this(ctx, 0)

  internal constructor(ctx: ParserRuleContext, offset: Int) : this(
    ctx.start.line,
    ctx.start.charPositionInLine + 1 + offset,
  )

  /**
   * The line number.
   *
   * The first line of the document is line 1.
   *
   * @return The line number (1..).
   */
  fun line(): Int = line

  /**
   * The column number.
   *
   * The first column of the document is column 1.
   *
   * @return The column number (1..).
   */
  fun column(): Int = column

  override fun equals(other: Any?): Boolean {
    if (other === this) return true
    if (other !is TomlPosition) return false
    return this.line == other.line && this.column == other.column
  }

  override fun hashCode(): Int = 31 * line + column

  override fun toString(): String = "line $line, column $column"

  companion object {
    /**
     * Create a position.
     *
     * @param line The line.
     * @param column The column.
     * @return A position.
     */
    @JvmStatic
    fun positionAt(line: Int, column: Int): TomlPosition {
      require(line >= 1) { "line must be >= 1" }
      require(column >= 1) { "column must be >= 1" }
      return TomlPosition(line, column)
    }
  }
}
