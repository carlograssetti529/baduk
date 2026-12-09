package com.baduklens.core.notation

import com.baduklens.core.model.Stone

/** "B" for Black and "W" for White - the way both SGF files and the engine name the players. */
internal fun stoneLetter(stone: Stone): String = if (stone == Stone.BLACK) "B" else "W"

/** The player for text that starts with "B" or "W" in either case ("B", "w", "Black" ...); `null` for anything else. */
internal fun stoneFromLetter(text: String): Stone? =
    when (text.trim().firstOrNull()?.uppercaseChar()) {
        'B' -> Stone.BLACK
        'W' -> Stone.WHITE
        else -> null
    }
