package com.baduklens.vision.internal

/** Cuts boards out of pictures and reads their stones. The real one is [NativeStoneReader]; tests bring their own. */
internal interface StoneReader {

    /** The board inside [corners] (8 numbers: x and y of the four grid corners, in pixels of [image]); `null` if that fails. */
    fun flatten(image: BgrImage, corners: DoubleArray, boardSize: Int): FlatBoard?

    /** The stones on [board]; `null` if that fails. */
    fun read(board: FlatBoard): StoneReading?
}

/** [StoneReader] backed by the C++ recogniser. */
internal object NativeStoneReader : StoneReader {

    override fun flatten(image: BgrImage, corners: DoubleArray, boardSize: Int): FlatBoard? =
        RecognizerNative.flatten(image.bytes, image.width, image.height, corners, boardSize)
            ?.takeIf { it.size == FlatBoard.byteCountFor(boardSize) }
            ?.let { FlatBoard(it, boardSize) }

    override fun read(board: FlatBoard): StoneReading? =
        RecognizerNative.readStones(board.bytes, board.boardSize)
            ?.let { StoneReadingText.parse(String(it, Charsets.UTF_8), board.boardSize) }
}

/**
 * What a second look found: the reading to show, whether it was made from a repaired picture, and
 * how many "white stones" were taken away because the grid lines showed through them.
 */
internal class Look(val reading: StoneReading, val fromRepairedPicture: Boolean, val falseWhites: Int = 0)

/**
 * A second look at the stones, once the grid has been found.
 *
 * The recogniser gives only one number for a whole board - the certainty of its least certain
 * point - and gives up below a limit. The second look reads the stones again and learns how certain
 * EVERY point is, so that the app can show the board with the doubtful points marked. And if the
 * reading is doubtful, it tries again on repaired copies of the picture ([ContrastRepair]) and keeps
 * the best reading ([BestReading]). Last, it takes away "white stones" that cannot be stones ([LineCheck]).
 */
internal class SecondLook(private val reader: StoneReader) {

    /** `null` if the board could not be cut out or read at all. */
    fun at(image: BgrImage, corners: List<Double>, boardSize: Int): Look? {
        val board = reader.flatten(image, corners.toDoubleArray(), boardSize) ?: return null
        val original = reader.read(board) ?: return null
        if (original.isSolid) return checked(original, board, fromRepairedPicture = false)

        val levels = ContrastRepair.levelsOf(board)
        val pictures = ContrastRepair.CURVES.map { curve -> ContrastRepair.repair(board, levels, curve) }
        val readings = pictures.map(reader::read)
        val chosen = BestReading.choose(original, readings.filterNotNull())
        if (chosen === original) return checked(original, board, fromRepairedPicture = false)
        return checked(chosen, pictures[readings.indexOf(chosen)], fromRepairedPicture = true)
    }

    /** [reading] without the "white stones" through which the grid lines of [picture] show. */
    private fun checked(reading: StoneReading, picture: FlatBoard, fromRepairedPicture: Boolean): Look {
        val falseWhites = LineCheck.falseWhites(picture, reading)
        return Look(reading.withEmptied(falseWhites), fromRepairedPicture, falseWhites.size)
    }
}
