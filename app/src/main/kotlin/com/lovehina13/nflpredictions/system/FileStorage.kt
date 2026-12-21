package com.lovehina13.nflpredictions.system

import com.lovehina13.nflpredictions.core.Storage
import java.io.File

/** Écriture atomique d'un fichier JSON (écrit dans un temporaire, puis renommé). */
class FileStorage(private val file: File) : Storage {
    override fun read(): String? = if (file.exists()) file.readText() else null

    @Synchronized
    override fun write(text: String) {
        val tmp = File(file.parentFile, file.name + ".tmp")
        tmp.writeText(text)
        if (!tmp.renameTo(file)) {
            file.writeText(text)
            tmp.delete()
        }
    }
}
