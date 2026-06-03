// Copyright The Tuweni Authors
// SPDX-License-Identifier: Apache-2.0
@file:Suppress("DEPRECATION")

package org.apache.tuweni.io

import com.google.common.annotations.VisibleForTesting
import com.google.errorprone.annotations.MustBeClosed
import org.apache.tuweni.io.Streams.enumerationStream
import java.io.IOException
import java.io.UncheckedIOException
import java.net.JarURLConnection
import java.net.MalformedURLException
import java.net.URI
import java.net.URISyntaxException
import java.net.URL
import java.net.URLClassLoader
import java.nio.file.FileSystems
import java.nio.file.FileVisitOption
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.Paths
import java.util.StringTokenizer
import java.util.regex.PatternSyntaxException
import java.util.stream.Stream

/**
 * Methods for resolving resources.
 *
 * Supports recursive discovery and glob matching on the filesystem and in jar archives.
 */
object Resources {

  // Lazily initialized on access
  private object Defaults {
    val CLASSLOADER: ClassLoader = run {
      var cl: ClassLoader?
      try {
        cl = Thread.currentThread().contextClassLoader
      } catch (e: Throwable) {
        // can't load thread context classloader
        cl = Resources::class.java.classLoader
        if (cl == null) {
          cl = ClassLoader.getSystemClassLoader()
        }
      }
      cl!!
    }
  }

  /**
   * Resolve resources using the default class loader.
   *
   * @param glob The glob pattern for matching resource paths against.
   * @return A stream of URLs to all resources.
   * @throws IOException If an I/O error occurs.
   */
  @JvmStatic
  @MustBeClosed
  @Throws(IOException::class)
  fun find(glob: String): Stream<URL> = find(Defaults.CLASSLOADER, glob)

  /**
   * Resolve resources using the default class loader.
   *
   * @param classLoader The class loader to use for resolving resources.
   * @param glob The glob pattern for matching resource paths against.
   * @return A stream of URLs to all resources.
   * @throws IOException If an I/O error occurs.
   */
  @JvmStatic
  @MustBeClosed
  @Suppress("MustBeClosedChecker")
  @Throws(IOException::class)
  fun find(classLoader: ClassLoader?, glob: String): Stream<URL> {
    if (glob.isEmpty()) {
      return Stream.empty()
    }
    val globParts = globRoot(glob)
    var root = globParts[0]

    while (root.isNotEmpty() && root[0] == '/') {
      root = root.substring(1)
    }

    val resources =
      if (classLoader != null) classLoader.getResources(root) else ClassLoader.getSystemResources(root)
    var stream = enumerationStream(resources)

    if ("" == root) {
      // stream will only contain file system references - will need to add all jar roots as well.
      stream = Stream.concat(stream, classLoaderJarRoots(classLoader))
    }

    if (globParts.size == 1) {
      return stream
    }

    val rest = globParts[1]
    return try {
      stream.flatMap { url ->
        try {
          // the mapped stream is closed after its contents have been placed into this stream
          find(url, rest)
        } catch (e: IOException) {
          throw UncheckedIOException(e)
        }
      }
    } catch (e: UncheckedIOException) {
      throw e.cause ?: e
    }
  }

  private fun classLoaderJarRoots(classLoader: ClassLoader?): Stream<URL> {
    return classLoaderJarRoots(classLoader, HashMap()).stream().map { uri ->
      try {
        uri.toURL()
      } catch (e: MalformedURLException) {
        // Should not happen
        throw RuntimeException(e)
      }
    }
  }

  private fun classLoaderJarRoots(
    classLoader: ClassLoader?,
    results: MutableMap<String, URI>,
  ): Collection<URI> {
    if (classLoader is URLClassLoader) {
      val urls = classLoader.urLs
      for (url in urls) {
        val urlPath: String =
          try {
            Paths.get(url.toURI()).toString()
          } catch (e: URISyntaxException) {
            // Should not happen
            throw RuntimeException(e)
          }
        if (!Files.isRegularFile(Paths.get(urlPath)) ||
          !(
            urlPath.endsWith(".jar") ||
              urlPath.endsWith(".war") ||
              urlPath.endsWith(".zip")
            )
        ) {
          continue
        }
        val jarUri: URI =
          try {
            URI("jar:" + url.toString() + "!/")
          } catch (e: URISyntaxException) {
            // Should not happen
            throw RuntimeException(e)
          }
        results[urlPath] = jarUri
      }
    }

    if (classLoader == ClassLoader.getSystemClassLoader()) {
      // "java.class.path" manifest evaluation...
      classPathManifestEntries(results)
    }

    if (classLoader == null) {
      return results.values
    }
    return classLoaderJarRoots(classLoader.parent, results)
  }

  private fun classPathManifestEntries(results: MutableMap<String, URI>) {
    val classPath = System.getProperty("java.class.path") ?: return

    val st = StringTokenizer(classPath, System.getProperty("path.separator"))
    while (st.hasMoreTokens()) {
      val entry = st.nextToken().trim()
      if (entry.isEmpty()) {
        continue
      }
      val path = Paths.get(entry)
      if (!Files.isRegularFile(path)) {
        continue
      }
      val jarUri: URI =
        try {
          URI("jar:" + path.toUri().toString() + "!/")
        } catch (e: URISyntaxException) {
          // Should not happen
          throw RuntimeException(e)
        }
      results[path.toString()] = jarUri
    }
  }

  @MustBeClosed
  @Throws(IOException::class)
  private fun find(baseUrl: URL, glob: String): Stream<URL> {
    return if (!isJarURL(baseUrl)) {
      findFileResources(baseUrl, glob)
    } else {
      findJarResources(baseUrl, glob)
    }
  }

  private fun isJarURL(url: URL): Boolean {
    val protocol = url.protocol
    return "jar" == protocol || "war" == protocol || "zip" == protocol
  }

  @MustBeClosed
  @Throws(IOException::class)
  private fun findFileResources(rootDirUrl: URL, glob: String): Stream<URL> {
    val rootDir: Path =
      try {
        Paths.get(rootDirUrl.toURI())
      } catch (e: URISyntaxException) {
        // Should not happen
        throw RuntimeException(e)
      }
    if (!Files.isDirectory(rootDir) || !Files.isReadable(rootDir)) {
      return Stream.empty()
    }

    val pathMatcher = rootDir.fileSystem.getPathMatcher("glob:$glob")
    return Files.walk(rootDir, FileVisitOption.FOLLOW_LINKS)
      .filter { path -> pathMatcher.matches(rootDir.relativize(path)) }
      .map { path ->
        try {
          path.toUri().toURL()
        } catch (e: MalformedURLException) {
          // should not happen
          throw RuntimeException(e)
        }
      }
  }

  @Throws(IOException::class)
  private fun findJarResources(baseUrl: URL, glob: String): Stream<URL> {
    val connection = baseUrl.openConnection()
    if (connection !is JarURLConnection) {
      // Not a jar file
      return Stream.empty()
    }
    connection.setUseCaches(false)
    val jarFile = connection.jarFile
    val jarEntry = connection.jarEntry
    val rootEntryPath = jarEntry?.name ?: ""
    val rootEntryLength = rootEntryPath.length

    // Use a PathMatcher for the default filesystem, which should be ok for the path segments from
    // the resource URIs
    val fileSystem = FileSystems.getDefault()
    val pathMatcher = fileSystem.getPathMatcher("glob:$glob")

    return enumerationStream(jarFile.entries()).flatMap { entry ->
      val entryPath = entry.name
      if (!entryPath.startsWith(rootEntryPath) || entryPath.length == rootEntryLength) {
        Stream.empty()
      } else {
        val relativePath = entryPath.substring(rootEntryLength)
        if (!pathMatcher.matches(fileSystem.getPath(relativePath))) {
          Stream.empty()
        } else {
          val entryURL: URL =
            try {
              URL(baseUrl, relativePath)
            } catch (e: MalformedURLException) {
              // should not happen
              throw RuntimeException(e)
            }
          Stream.of(entryURL)
        }
      }
    }
  }

  @VisibleForTesting
  @JvmStatic
  fun globRoot(glob: String): Array<String> {
    val length = glob.length
    var j = 0
    var i = 0
    while (i < length) {
      val c = glob[i]
      when (c) {
        '/' -> j = i
        '\\' -> {
          i++
          if (i >= length) {
            throw PatternSyntaxException(
              "Invalid escape character at end of glob pattern",
              glob,
              length - 1,
            )
          }
        }
        '*', '?', '[', '{' ->
          return if (i == 0) {
            arrayOf("", glob)
          } else {
            arrayOf(unescape(glob.substring(0, j)), glob.substring(j + 1))
          }
        else -> {
          // move on to next char
        }
      }
      ++i
    }
    return arrayOf(unescape(glob))
  }

  private fun unescape(glob: String): String {
    val length = glob.length
    val builder = StringBuilder(length)
    var i = 0
    while (i < length) {
      val c = glob[i]
      if (c == '\\') {
        ++i
        check(i < length)
      }
      builder.append(glob[i])
      ++i
    }
    return builder.toString()
  }
}
