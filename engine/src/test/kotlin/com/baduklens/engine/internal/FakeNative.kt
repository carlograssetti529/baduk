package com.baduklens.engine.internal

import java.io.File
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.LinkedBlockingQueue

/**
 * A scripted KataGo for the tests. It reads its board size from the config file like the real one,
 * answers the version request, remembers every search that reaches it, and answers a search at
 * once or when the test says so.
 *
 * The real KataGo ends the whole app when it gets a larger board than it was started for.
 * This one writes such a search into [tooLarge] instead - a list that must stay empty.
 */
internal class FakeNative : NativeEngine {

    /** A search as the engine received it. [run] counts the starts, from 1. */
    data class Asked(val run: Int, val id: String, val boardSize: Int)

    /** The board sizes of all starts, in order. */
    val starts = CopyOnWriteArrayList<Int>()
    val asked = CopyOnWriteArrayList<Asked>()
    val tooLarge = CopyOnWriteArrayList<Asked>()

    /** Every line the engine received, of whatever kind. */
    val received = CopyOnWriteArrayList<String>()

    /** `false`: a search stays open until [answerAll]. */
    @Volatile var answersAtOnce = true

    /** `false`: the version request gets no answer until [finishLoading] - the network is "still loading". */
    @Volatile var loadsAtOnce = true

    /** Set to make the next start fail the way KataGo does when it cannot read its network: it ends while loading. */
    @Volatile var nextStartFails: String? = null

    /** `false`: a stop that was asked for takes until [finishStopping]. */
    @Volatile var stopsAtOnce = true
    @Volatile var stopRequested = false
        private set

    private val responses = LinkedBlockingQueue<String>()
    private val logs = LinkedBlockingQueue<String>()
    private val open = CopyOnWriteArrayList<String>()
    @Volatile private var running = false
    @Volatile private var boardSize = 0
    @Volatile private var waitingVersionId: String? = null
    @Volatile private var error = ""

    @Synchronized
    override fun start(configPath: ByteArray, modelPath: ByteArray): Boolean {
        if (running) return false
        boardSize = checkNotNull(EngineConfigFile.boardSizeIn(File(String(configPath)).readText())) { "no board size in the config" }
        starts += boardSize
        error = ""
        stopRequested = false
        running = true
        return true
    }

    @Synchronized
    override fun send(line: ByteArray): Boolean {
        if (!running) return false
        val text = String(line)
        received += text
        val id = field(text, "id")
        when {
            "query_version" in text -> when {
                nextStartFails != null -> end(nextStartFails!!).also { nextStartFails = null }
                loadsAtOnce -> version(id)
                else -> waitingVersionId = id
            }
            "terminate" in text -> field(text, "terminateId").let { if (open.remove(it)) responses.put(NO_RESULT.replace("ID", it)) }
            else -> {
                val search = Asked(starts.size, id, Regex("\"boardXSize\":(\\d+)").find(text)!!.groupValues[1].toInt())
                asked += search
                if (search.boardSize > boardSize) tooLarge += search
                open += id
                if (answersAtOnce) answerAll()
            }
        }
        return true
    }

    override fun readResponse(): ByteArray? = responses.take().takeIf { it != END }?.toByteArray()

    override fun readLog(): ByteArray? = logs.take().takeIf { it != END }?.toByteArray()

    override fun requestStop() {
        stopRequested = true
        if (stopsAtOnce) end("")
    }

    override fun isRunning(): Boolean = running

    override fun lastError(): ByteArray = error.toByteArray()

    /** Answers every open search with a final result. */
    @Synchronized
    fun answerAll() {
        open.forEach { responses.put(FINAL.replace("ID", it)) }
        open.clear()
    }

    /** The network is loaded: the waiting version request is answered. */
    @Synchronized
    fun finishLoading() {
        waitingVersionId?.let(::version)
        waitingVersionId = null
    }

    /** KataGo ends by itself, as after an error of its own. */
    fun crash(why: String) = end(why)

    /** The stop that was asked for is over. */
    fun finishStopping() = end("")

    /** Ends every wait a test has set up. A test that fails half-way must end, not hang on an answer that never comes. */
    fun letGo() {
        loadsAtOnce = true
        answersAtOnce = true
        stopsAtOnce = true
        finishLoading()
        answerAll()
        if (stopRequested) finishStopping()
    }

    @Synchronized
    private fun end(why: String) {
        if (!running) return
        running = false
        error = why
        open.clear()
        waitingVersionId = null
        responses.put(END)
        logs.put(END)
    }

    private fun version(id: String) = responses.put("""{"action":"query_version","git_hash":"test","id":"$id","version":"1.18.2"}""")

    private fun field(text: String, name: String): String = Regex("\"$name\":\"([^\"]+)\"").find(text)!!.groupValues[1]

    private companion object {
        const val END = "<end>"
        const val NO_RESULT = """{"id":"ID","isDuringSearch":false,"noResults":true,"turnNumber":0}"""
        const val FINAL = """{"id":"ID","isDuringSearch":false,"moveInfos":[{"move":"B2","order":0,"visits":5,""" +
            """"winrate":0.5,"scoreLead":1.0,"prior":0.1,"pv":["B2"]}],"rootInfo":{"winrate":0.5,"scoreLead":1.0,"visits":5}}"""
    }
}
