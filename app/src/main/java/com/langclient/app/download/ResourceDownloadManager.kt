package com.langclient.app.download

import java.io.File
import java.security.MessageDigest

enum class DownloadState {
    IDLE,
    QUEUED,
    VERIFYING,
    DOWNLOADING,
    VERIFIED,
    FAILED,
    CANCELLED
}

data class ResourceEntry(
    val id: String,
    val localPath: String,
    val httpsUrl: String,
    val expectedSha256: String?,
    val expectedSizeBytes: Long?
)

data class VerificationReport(
    val exists: Boolean,
    val sizeBytes: Long,
    val sha256: String?,
    val matchesChecksum: Boolean?,
    val message: String
)

class ResourceDownloadManager {

    fun verifyLocalFile(file: File, expectedSha256: String? = null, expectedSizeBytes: Long? = null): VerificationReport {
        if (!file.exists() || !file.isFile) {
            return VerificationReport(
                exists = false,
                sizeBytes = 0L,
                sha256 = null,
                matchesChecksum = false,
                message = "Missing local file: ${file.path}"
            )
        }

        val size = file.length()
        if (expectedSizeBytes != null && size != expectedSizeBytes) {
            return VerificationReport(
                exists = true,
                sizeBytes = size,
                sha256 = null,
                matchesChecksum = false,
                message = "Size mismatch: got $size, expected $expectedSizeBytes"
            )
        }

        val digest = sha256(file)
        val matched = expectedSha256?.let { it.equals(digest, ignoreCase = true) }
        return VerificationReport(
            exists = true,
            sizeBytes = size,
            sha256 = digest,
            matchesChecksum = matched,
            message = when (matched) {
                true -> "Verified (SHA-256 match)"
                false -> "SHA-256 mismatch"
                null -> "Present (no expected SHA-256 provided)"
            }
        )
    }

    fun validateHttpsUrl(url: String): Boolean {
        return url.startsWith("https://", ignoreCase = true)
    }

    private fun sha256(file: File): String {
        val md = MessageDigest.getInstance("SHA-256")
        file.inputStream().use { input ->
            val buf = ByteArray(65536)
            while (true) {
                val read = input.read(buf)
                if (read <= 0) break
                md.update(buf, 0, read)
            }
        }
        return md.digest().joinToString("") { "%02x".format(it) }
    }
}
