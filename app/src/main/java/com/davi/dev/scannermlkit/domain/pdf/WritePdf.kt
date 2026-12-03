package com.davi.dev.scannermlkit.domain.pdf

import java.io.File
import java.io.FileOutputStream
import java.io.OutputStream

/** Writes [file] with [write]; when it returns false or throws, the partial file is deleted. */
inline fun writePdf(
    file: File,
    write: (OutputStream) -> Boolean,
): Boolean {
    var done = false
    try {
        done = FileOutputStream(file).use(write)
        return done
    } finally {
        if (!done) file.delete()
    }
}
