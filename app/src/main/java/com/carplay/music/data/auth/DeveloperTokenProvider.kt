package com.carplay.music.data.auth

import com.carplay.music.BuildConfig

object DeveloperTokenProvider {
    fun getOrNull(): String? =
        BuildConfig.MUSICKIT_DEVELOPER_TOKEN.trim().takeIf { it.isNotEmpty() }
}
