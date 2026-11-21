package com.poggymane.vidyo.data.storage

/**
 * Case-insensitive name ordering that compares runs of digits by their numeric value,
 * so "Episode 2" sorts before "Episode 10".
 */
object NaturalOrderComparator : Comparator<String> {

    private val chunkPattern = Regex("""\d+|\D+""")

    override fun compare(first: String, second: String): Int {
        val firstChunks = chunksOf(first)
        val secondChunks = chunksOf(second)

        for ((firstChunk, secondChunk) in firstChunks.zip(secondChunks)) {
            val result = compareChunks(firstChunk, secondChunk)
            if (result != 0) return result
        }
        return firstChunks.size.compareTo(secondChunks.size)
    }

    private fun chunksOf(name: String): List<String> =
        chunkPattern.findAll(name.lowercase()).map { it.value }.toList()

    private fun compareChunks(first: String, second: String): Int {
        val bothNumeric = first[0].isDigit() && second[0].isDigit()
        if (!bothNumeric) return first.compareTo(second)

        val firstNumber = first.trimStart('0')
        val secondNumber = second.trimStart('0')
        return compareValuesBy(firstNumber, secondNumber, { it.length }, { it })
    }
}
