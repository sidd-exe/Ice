package com.savagetomato.ice.domain.model

/** Epoch seconds for both the Debug timeline and the launcher preview. */
internal data class ContestPreview(val firstStart: Long, val rounds: Int) {
    init {
        require(rounds in 0..2)
    }

    fun start(index: Int) = firstStart + index * INTERVAL_SECONDS
    val end get() = start(rounds)

    fun nextBoundary(now: Long): Long = (0 until rounds)
        .firstOrNull { start(it) > now }?.let(::start) ?: end

    companion object {
        const val INTERVAL_SECONDS = 30L
    }
}
