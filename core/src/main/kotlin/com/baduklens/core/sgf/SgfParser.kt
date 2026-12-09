package com.baduklens.core.sgf

/**
 * Splits the text of an SGF file into nodes. This is what SGF looks like:
 *
 *     (;SZ[19]KM[6.5];B[pd];W[dp](;B[pp];W[dd])(;B[dd]))
 *
 *     ( ... )       a game; inside a game every further "( ... )" is one variation
 *     ;             starts a node - one step of the game
 *     AB[pd][dp]    a property: a name in capital letters, then one or more values in square brackets
 *
 * Only the main line is read: at every branch the first variation is followed and the others are
 * never looked at. Blanks and line breaks may stand anywhere between these parts.
 *
 * Use one parser for one text.
 */
internal class SgfParser(private val text: String) {
    private var index = 0

    /** The nodes of the main line, in order; `null` if the text is not SGF. */
    fun mainLine(): List<SgfNode>? {
        // The game begins at the first "(;". Whatever stands before it (a byte order mark, a mail header) is skipped.
        index = GAME_START.find(text)?.range?.first ?: return null
        val nodes = ArrayList<SgfNode>()
        while (true) {
            skipBlanks()
            when (peek()) {
                '(' -> index++ // the game itself, or the first variation of a branch: carry on inside it
                ';' -> {
                    index++
                    nodes.add(readNode() ?: return null)
                }
                ')' -> return nodes // the main line ends here; what follows belongs to other variations
                else -> return null // something that is not SGF, or the text stops in the middle of the game
            }
        }
    }

    /** Reads the properties of one node, up to the next ";", "(" or ")". `null` if a property is malformed. */
    private fun readNode(): SgfNode? {
        val properties = LinkedHashMap<String, MutableList<String>>()
        while (true) {
            skipBlanks()
            val name = readName()
            if (name.isEmpty()) return SgfNode(properties) // no further property: the node is complete
            skipBlanks()
            if (peek() != '[') return null // a property needs at least one value
            // A property that is written twice in a node counts as one property with all the values.
            val values = properties.getOrPut(name) { ArrayList() }
            while (peek() == '[') {
                values.add(readValue() ?: return null)
                skipBlanks()
            }
        }
    }

    /** Reads the capital letters of a property name. Empty if there is no name at this place. */
    private fun readName(): String {
        val start = index
        while (peek()?.isUpperCase() == true) index++
        return text.substring(start, index)
    }

    /**
     * Reads one value "[...]" and returns the text between the brackets. A "\" makes the character
     * after it plain text, so "\]" does not end the value. `null` if the closing "]" is missing.
     */
    private fun readValue(): String? {
        index++ // the opening "["
        val value = StringBuilder()
        while (index < text.length) {
            val character = text[index++]
            when {
                character == ']' -> return value.toString()
                character == '\\' && index < text.length -> value.append(text[index++])
                else -> value.append(character)
            }
        }
        return null
    }

    private fun skipBlanks() {
        while (peek()?.isWhitespace() == true) index++
    }

    /** The character at the reading position, or `null` at the end of the text. */
    private fun peek(): Char? = text.getOrNull(index)

    private companion object {
        val GAME_START = Regex("""\(\s*;""")
    }
}
