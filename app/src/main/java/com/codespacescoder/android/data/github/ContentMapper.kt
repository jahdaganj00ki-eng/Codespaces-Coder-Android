package com.codespacescoder.android.data.github

import com.codespacescoder.android.core.error.AppError
import com.codespacescoder.android.domain.model.ContentFile
import java.util.Base64

private const val MAX_EDITABLE_BYTES = 1024 * 1024

fun ContentDto.toContentFile(): ContentFile {
    val resolvedPath = path.orEmpty()
    val resolvedSha = sha.orEmpty()
    val raw = content.orEmpty()
    val decoded = if (encoding == "base64") {
        if (raw.isEmpty()) "" else String(Base64.getDecoder().decode(raw), Charsets.UTF_8)
    } else {
        raw
    }
    if (decoded.isEmpty() && (size ?: 0) > MAX_EDITABLE_BYTES) {
        throw AppError.Api("Datei zu groß für MVP-Editor")
    }
    return ContentFile(path = resolvedPath, content = decoded, sha = resolvedSha)
}