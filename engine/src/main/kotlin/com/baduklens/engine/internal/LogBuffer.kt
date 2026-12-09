package com.baduklens.engine.internal

/** Remembers the newest log lines of the engine. Safe to use from several threads. */
internal class LogBuffer(private val capacity: Int = 300) {

    private val lines = ArrayDeque<String>()

    @Synchronized
    fun add(line: String) {
        if (lines.size == capacity) lines.removeFirst()
        lines.addLast(line)
    }

    /** The remembered lines, oldest first. */
    @Synchronized
    fun snapshot(): List<String> = lines.toList()
}
