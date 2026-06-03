// Copyright The Tuweni Authors
// SPDX-License-Identifier: Apache-2.0
package org.apache.tuweni.toml

import org.antlr.v4.runtime.CharStream
import org.antlr.v4.runtime.CharStreams
import java.io.IOException
import java.io.InputStream
import java.io.Reader
import java.nio.channels.ReadableByteChannel
import java.nio.file.Path
import java.util.StringJoiner
import java.util.regex.Pattern

/** Methods for parsing data stored in Tom's Obvious, Minimal Language (TOML). */
object Toml {

  private val simpleKeyPattern: Pattern = Pattern.compile("^[A-Za-z0-9_-]+$")

  /**
   * Parse a TOML string.
   *
   * @param input The input to parse.
   * @return The parse result.
   */
  @JvmStatic
  fun parse(input: String): TomlParseResult = parse(input, TomlVersion.LATEST)

  /**
   * Parse a TOML string.
   *
   * @param input The input to parse.
   * @param version The version level to parse at.
   * @return The parse result.
   */
  @JvmStatic
  fun parse(input: String, version: TomlVersion): TomlParseResult {
    val stream: CharStream = CharStreams.fromString(input)
    return Parser.parse(stream, version.canonical)
  }

  /**
   * Parse a TOML file.
   *
   * @param file The input file to parse.
   * @return The parse result.
   * @throws IOException If an IO error occurs.
   */
  @JvmStatic
  @Throws(IOException::class)
  fun parse(file: Path): TomlParseResult = parse(file, TomlVersion.LATEST)

  /**
   * Parse a TOML file.
   *
   * @param file The input file to parse.
   * @param version The version level to parse at.
   * @return The parse result.
   * @throws IOException If an IO error occurs.
   */
  @JvmStatic
  @Throws(IOException::class)
  fun parse(file: Path, version: TomlVersion): TomlParseResult {
    val stream: CharStream = CharStreams.fromPath(file)
    return Parser.parse(stream, version.canonical)
  }

  /**
   * Parse a TOML input stream.
   *
   * @param `is` The input stream to read the TOML document from.
   * @return The parse result.
   * @throws IOException If an IO error occurs.
   */
  @JvmStatic
  @Throws(IOException::class)
  fun parse(`is`: InputStream): TomlParseResult = parse(`is`, TomlVersion.LATEST)

  /**
   * Parse a TOML input stream.
   *
   * @param `is` The input stream to read the TOML document from.
   * @param version The version level to parse at.
   * @return The parse result.
   * @throws IOException If an IO error occurs.
   */
  @JvmStatic
  @Throws(IOException::class)
  fun parse(`is`: InputStream, version: TomlVersion): TomlParseResult {
    val stream: CharStream = CharStreams.fromStream(`is`)
    return Parser.parse(stream, version.canonical)
  }

  /**
   * Parse a TOML reader.
   *
   * @param reader The reader to obtain the TOML document from.
   * @return The parse result.
   * @throws IOException If an IO error occurs.
   */
  @JvmStatic
  @Throws(IOException::class)
  fun parse(reader: Reader): TomlParseResult = parse(reader, TomlVersion.LATEST)

  /**
   * Parse a TOML input stream.
   *
   * @param reader The reader to obtain the TOML document from.
   * @param version The version level to parse at.
   * @return The parse result.
   * @throws IOException If an IO error occurs.
   */
  @JvmStatic
  @Throws(IOException::class)
  fun parse(reader: Reader, version: TomlVersion): TomlParseResult {
    val stream: CharStream = CharStreams.fromReader(reader)
    return Parser.parse(stream, version.canonical)
  }

  /**
   * Parse a TOML reader.
   *
   * @param channel The channel to read the TOML document from.
   * @return The parse result.
   * @throws IOException If an IO error occurs.
   */
  @JvmStatic
  @Throws(IOException::class)
  fun parse(channel: ReadableByteChannel): TomlParseResult = parse(channel, TomlVersion.LATEST)

  /**
   * Parse a TOML input stream.
   *
   * @param channel The channel to read the TOML document from.
   * @param version The version level to parse at.
   * @return The parse result.
   * @throws IOException If an IO error occurs.
   */
  @JvmStatic
  @Throws(IOException::class)
  fun parse(channel: ReadableByteChannel, version: TomlVersion): TomlParseResult {
    val stream: CharStream = CharStreams.fromChannel(channel)
    return Parser.parse(stream, version.canonical)
  }

  /**
   * Parse a dotted key into individual parts.
   *
   * @param dottedKey A dotted key (e.g. `server.address.port`).
   * @return A list of individual keys in the path.
   * @throws IllegalArgumentException If the dotted key cannot be parsed.
   */
  @JvmStatic
  fun parseDottedKey(dottedKey: String): List<String> = Parser.parseDottedKey(dottedKey)

  /**
   * Join a list of keys into a single dotted key string.
   *
   * @param path The list of keys that form the path.
   * @return The path string.
   */
  @JvmStatic
  fun joinKeyPath(path: List<String>): String {
    val joiner = StringJoiner(".")
    for (key in path) {
      if (simpleKeyPattern.matcher(key).matches()) {
        joiner.add(key)
      } else {
        joiner.add("\"" + tomlEscape(key) + '"')
      }
    }
    return joiner.toString()
  }

  /**
   * Get the canonical form of the dotted key.
   *
   * @param dottedKey A dotted key (e.g. `server.address.port`).
   * @return The canonical form of the dotted key.
   * @throws IllegalArgumentException If the dotted key cannot be parsed.
   */
  @JvmStatic
  fun canonicalDottedKey(dottedKey: String): String = joinKeyPath(parseDottedKey(dottedKey))

  /**
   * Escape a text string using the TOML escape sequences.
   *
   * @param text The text string to escape.
   * @return A [StringBuilder] holding the results of escaping the text.
   */
  @JvmStatic
  fun tomlEscape(text: String): StringBuilder {
    val out = StringBuilder()
    var i = 0
    while (i < text.length) {
      val codepoint = text.codePointAt(i)
      if (Character.charCount(codepoint) > 1) {
        out.append("\\U").append(String.format("%08x", codepoint))
        i += 2
        continue
      }
      val ch = Character.toChars(codepoint)[0]
      if (ch == '\'') {
        out.append("\\'")
        i++
        continue
      }
      if (ch.code in 0x20..0x7E) {
        out.append(ch)
        i++
        continue
      }
      when (ch) {
        '\t' -> out.append("\\t")
        '\b' -> out.append("\\b")
        '\n' -> out.append("\\n")
        '\r' -> out.append("\\r")
        '\u000C' -> out.append("\\f")
        else -> out.append("\\u").append(String.format("%04x", codepoint))
      }
      i++
    }
    return out
  }
}
