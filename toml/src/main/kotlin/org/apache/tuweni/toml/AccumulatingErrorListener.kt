// Copyright The Tuweni Authors
// SPDX-License-Identifier: Apache-2.0
package org.apache.tuweni.toml

import org.antlr.v4.runtime.BaseErrorListener
import org.antlr.v4.runtime.InputMismatchException
import org.antlr.v4.runtime.NoViableAltException
import org.antlr.v4.runtime.Parser
import org.antlr.v4.runtime.RecognitionException
import org.antlr.v4.runtime.Recognizer
import org.antlr.v4.runtime.Token
import org.antlr.v4.runtime.misc.IntervalSet
import org.apache.tuweni.toml.TomlPosition.Companion.positionAt
import org.apache.tuweni.toml.internal.TomlLexer
import java.util.stream.Collectors
import java.util.stream.IntStream

internal class AccumulatingErrorListener : BaseErrorListener(), ErrorReporter {

  private val errors: MutableList<TomlParseError> = ArrayList()

  override fun syntaxError(
    recognizer: Recognizer<*, *>?,
    offendingSymbol: Any?,
    line: Int,
    charPosition: Int,
    msg: String?,
    e: RecognitionException?,
  ) {
    val position = positionAt(line, charPosition + 1)

    if (e is InputMismatchException || e is NoViableAltException) {
      val message = getMessage(e!!.offendingToken, getExpected(e))
      reportError(message, position)
      return
    }

    if (offendingSymbol is Token && recognizer is Parser) {
      val message = getMessage(offendingSymbol, getExpected(recognizer.expectedTokens))
      reportError(message, position)
      return
    }

    reportError(msg ?: "", position)
  }

  override fun reportError(error: TomlParseError) {
    errors.add(error)
  }

  private fun reportError(message: String, position: TomlPosition) {
    reportError(TomlParseError(message, position))
  }

  fun errors(): List<TomlParseError> = errors

  private fun getMessage(token: Token, expected: String): String =
    "Unexpected " + getTokenName(token) + ", expected " + expected

  companion object {
    private fun getTokenName(token: Token): String {
      return when (token.type) {
        TomlLexer.NewLine -> "end of line"
        TomlLexer.EOF -> "end of input"
        else -> "'" + Toml.tomlEscape(token.text) + '\''
      }
    }

    private fun getExpected(e: RecognitionException): String = getExpected(e.expectedTokens)

    private fun getExpected(expectedTokens: IntervalSet): String {
      val sortedNames: List<String> = expectedTokens.intervals.stream()
        .flatMap { i -> IntStream.rangeClosed(i.a, i.b).boxed() }
        .flatMap { TokenName.namesForToken(it) }
        .sorted()
        .distinct()
        .map { it.displayName() }
        .collect(Collectors.toList())

      val builder = StringBuilder()
      val count = sortedNames.size
      for (i in 0 until count) {
        builder.append(sortedNames[i])
        if (i < count - 2) {
          builder.append(", ")
        } else if (i == count - 2) {
          if (count >= 3) {
            builder.append(',')
          }
          builder.append(" or ")
        }
      }
      return builder.toString()
    }
  }
}
