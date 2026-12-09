package com.baduklens.core.sgf

/**
 * One step of an SGF file: the properties written after one ";".
 * For example the node ";B[pd]C[nice move]" has the property B with the value "pd" and the
 * property C with the value "nice move".
 */
internal class SgfNode(private val properties: Map<String, List<String>>) {

    /** Every value of property [name], without blanks around it. Empty if the node does not have the property. */
    fun values(name: String): List<String> = properties[name].orEmpty().map { it.trim() }

    /** The first value of property [name], or `null` if the node does not have the property. */
    fun value(name: String): String? = values(name).firstOrNull()
}
