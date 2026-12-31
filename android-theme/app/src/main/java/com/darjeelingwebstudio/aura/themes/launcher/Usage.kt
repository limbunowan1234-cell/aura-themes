package com.darjeelingwebstudio.aura.themes.launcher

/**
 * Smart suggestions (like Smart Launcher / Pixel): counts launches per app in four parts of the
 * day, so the drawer can suggest what you usually open now. Stored only on the phone.
 */
object Usage {
    const val SLOTS = 4

    /** 0 night (0–5), 1 morning (6–11), 2 afternoon (12–17), 3 evening (18–23). */
    fun slot(hour: Int): Int = (hour.coerceIn(0, 23)) / 6

    fun encode(map: Map<String, IntArray>): String =
        map.entries.joinToString("\n") { (k, v) -> k + "\t" + v.joinToString(",") }

    fun decode(raw: String?): MutableMap<String, IntArray> {
        val out = mutableMapOf<String, IntArray>()
        raw.orEmpty().lines().forEach { line ->
            val tab = line.indexOf('\t')
            if (tab <= 0) return@forEach
            val nums = line.substring(tab + 1).split(',').mapNotNull { it.toIntOrNull() }
            if (nums.size == SLOTS) out[line.substring(0, tab)] = nums.toIntArray()
        }
        return out
    }

    fun record(map: MutableMap<String, IntArray>, key: String, hour: Int) {
        val counts = map.getOrPut(key) { IntArray(SLOTS) }
        counts[slot(hour)]++
        // Keep numbers small so old habits fade: halve everything once any count gets big.
        if (counts[slot(hour)] > 200) map.values.forEach { a -> for (i in a.indices) a[i] /= 2 }
    }

    fun score(counts: IntArray?, hour: Int): Int = if (counts == null) 0 else counts[slot(hour)] * 3 + counts.sum()

    /** Top [n] keys for this hour, among [keys]. Apps never opened are not suggested. */
    fun suggest(map: Map<String, IntArray>, keys: Collection<String>, hour: Int, n: Int = 5): List<String> =
        keys.map { it to score(map[it], hour) }.filter { it.second > 0 }
            .sortedByDescending { it.second }.take(n).map { it.first }
}
