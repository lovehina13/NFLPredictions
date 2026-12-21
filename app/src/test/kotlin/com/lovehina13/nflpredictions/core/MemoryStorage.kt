package com.lovehina13.nflpredictions.core

class MemoryStorage(var text: String? = null) : Storage {
    override fun read() = text
    override fun write(text: String) { this.text = text }
}
