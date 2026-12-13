package com.awasigogera.quranscan.reader.audio

/** Main-thread download epoch. Cancelling or restarting repair invalidates old callbacks. */
internal class FullRecitationDownloadGeneration {
    private var value = 0L
    fun capture(): Long = value
    fun invalidate() { value++ }
    fun accepts(token: Long): Boolean = token == value
}
