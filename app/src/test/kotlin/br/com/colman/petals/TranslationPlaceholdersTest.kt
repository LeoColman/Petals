package br.com.colman.petals

import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldBeEmpty
import org.w3c.dom.Element
import java.io.File
import java.util.Locale
import javax.xml.parsers.DocumentBuilderFactory

/**
 * Formats every translated string with the arguments the app hands its English original, the way
 * getString does. A placeholder that arrives malformed or retyped from Weblate (%$2s for %2$s, %d for
 * %s) throws on the first phone that shows it, and most of these strings only show up in a dialog or
 * once there is data, where no screen-by-screen test reaches.
 */
class TranslationPlaceholdersTest : FunSpec({

  val resources = File("src/main/res")
  val english = stringsIn(resources.resolve("values/strings.xml"))

  val translations = resources
    .listFiles { dir -> dir.name.startsWith("values-") && dir.resolve("strings.xml").exists() }
    .orEmpty()
    .sortedBy { it.name }

  translations.forEach { dir ->
    test("${dir.name} formats with the arguments its English strings get") {
      val broken = stringsIn(dir.resolve("strings.xml")).mapNotNull { (name, texts) ->
        val arguments = english[name]?.let(::argumentsFor) ?: return@mapNotNull null
        texts.firstNotNullOfOrNull { text ->
          runCatching { String.format(Locale.ROOT, text, *arguments) }.exceptionOrNull()?.let { "$name: $text ($it)" }
        }
      }

      broken.shouldBeEmpty()
    }
  }
})

/** Each string's text, or each plural's items, by name. Strings Android never formats are left out. */
private fun stringsIn(file: File): Map<String, List<String>> {
  val root = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(file).documentElement
  val strings = root.elements("string")
    .filter { it.getAttribute("formatted") != "false" }
    .associate { it.getAttribute("name") to listOf(it.textContent) }
  val plurals = root.elements("plurals")
    .associate { plural -> plural.getAttribute("name") to plural.elements("item").map { it.textContent } }
  return strings + plurals
}

private fun Element.elements(tag: String): List<Element> {
  val nodes = getElementsByTagName(tag)
  return (0 until nodes.length).map { nodes.item(it) as Element }
}

private val Placeholder = Regex("""%(?:(\d+)\$)?[-#+ 0,(]*\d*(?:\.\d+)?([sdfxc])""")

/**
 * One argument per placeholder of the English texts, typed as its conversion asks, or null when English
 * has none: the app then calls getString without arguments and Android shows the text as it is.
 */
private fun argumentsFor(texts: List<String>): Array<Any>? {
  val conversions = texts.flatMap { text ->
    Placeholder.findAll(text.replace("%%", "")).mapIndexed { order, match ->
      val index = match.groupValues[1].toIntOrNull() ?: (order + 1)
      index to match.groupValues[2].single()
    }.toList()
  }.toMap()
  if (conversions.isEmpty()) return null

  return Array(conversions.keys.max()) { position ->
    when (conversions[position + 1]) {
      'd', 'x' -> 1
      'f' -> 1.0
      'c' -> 'c'
      else -> "text"
    }
  }
}
