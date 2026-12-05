package com.animarkode.lida.data.model.progress

/** Progress that carries a video timecode, e.g. "1:12:40". */
interface TimedProgress {
    val timestamp: String?
}
