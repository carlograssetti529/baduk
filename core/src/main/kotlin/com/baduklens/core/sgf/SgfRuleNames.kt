package com.baduklens.core.sgf

import com.baduklens.core.model.RuleSet

/** The name of [rules] as this app writes it into the RU property of an SGF file. */
internal fun sgfNameOf(rules: RuleSet): String =
    when (rules) {
        RuleSet.KOREAN -> "Korean"
        RuleSet.JAPANESE -> "Japanese"
        RuleSet.CHINESE -> "Chinese"
        RuleSet.AGA -> "AGA"
        RuleSet.NEW_ZEALAND -> "NZ"
        RuleSet.TROMP_TAYLOR -> "Tromp-Taylor"
    }

/**
 * The rule set for the RU text of an SGF file. Programs spell the names in many ways ("Japanese",
 * "chinese", "New Zealand", "Tromp-Taylor" ...), so this only looks for the telling word.
 * Korean rules are used when the file names no rules or names rules this app does not offer.
 */
internal fun ruleSetFromSgf(text: String?): RuleSet {
    val name = text.orEmpty().trim().lowercase()
    return when {
        "korean" in name -> RuleSet.KOREAN
        "japanese" in name -> RuleSet.JAPANESE
        "chinese" in name -> RuleSet.CHINESE
        "aga" in name -> RuleSet.AGA
        name == "nz" || "zealand" in name -> RuleSet.NEW_ZEALAND
        "tromp" in name -> RuleSet.TROMP_TAYLOR
        else -> RuleSet.KOREAN
    }
}
