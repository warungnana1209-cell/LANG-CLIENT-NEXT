package com.langclient.core.settings

object ProfileValidator {
    private val NICK_REGEX = Regex("^[A-Za-z0-9_\\[\\]]{3,24}$")

    fun validateNickname(raw: String): String? {
        val trimmed = raw.trim()
        if (!NICK_REGEX.matches(trimmed)) {
            return "Nickname 3-24 karakter (huruf, angka, _, [])."
        }
        return null
    }

    fun clampFps(fps: Int): Int = fps.coerceIn(30, 120)
}
