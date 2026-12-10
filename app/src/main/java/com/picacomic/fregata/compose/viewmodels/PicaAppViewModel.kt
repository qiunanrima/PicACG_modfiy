package com.picacomic.fregata.compose.viewmodels

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import com.picacomic.fregata.utils.e
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull

class PicaAppViewModel(application: Application) : AndroidViewModel(application) {
    companion object {
        private const val SECRET = "pb6XkQ94iBBny1WUAxY0dY5fksexw0dt"
    }

    private val appContext = getApplication<Application>()
    private var initializedTitle: String? = null
    private var initializedLink: String? = null

    var title by mutableStateOf("")
        private set

    var authenticatedLink by mutableStateOf<String?>(null)
        private set

    var invalidLinkEvent by mutableIntStateOf(0)
        private set

    fun initialize(inputTitle: String, inputLink: String) {
        if (initializedTitle == inputTitle && initializedLink == inputLink) return
        initializedTitle = inputTitle
        initializedLink = inputLink
        title = inputTitle

        val url = inputLink.toHttpUrlOrNull()
        if (url == null) {
            authenticatedLink = null
            invalidLinkEvent++
            return
        }

        authenticatedLink = url.newBuilder()
            .setQueryParameter("token", e.z(appContext).orEmpty())
            .setQueryParameter("secret", SECRET)
            .build()
            .toString()
    }
}
