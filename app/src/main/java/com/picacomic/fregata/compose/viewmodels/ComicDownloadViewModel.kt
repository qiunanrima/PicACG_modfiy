package com.picacomic.fregata.compose.viewmodels

import android.app.Application
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.neverEqualPolicy
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.localbroadcastmanager.content.LocalBroadcastManager
import com.picacomic.fregata.b.d
import com.picacomic.fregata.objects.ComicEpisodeObject
import com.picacomic.fregata.objects.ComicPageObject
import com.picacomic.fregata.objects.databaseTable.DownloadComicEpisodeObject
import com.picacomic.fregata.objects.databaseTable.DownloadComicPageObject
import com.picacomic.fregata.objects.responses.DataClass.ComicEpisodeResponse.ComicEpisodeResponse
import com.picacomic.fregata.objects.responses.DataClass.ComicPageResponse.ComicPagesResponse
import com.picacomic.fregata.objects.responses.GeneralResponse
import com.picacomic.fregata.services.DownloadService
import com.picacomic.fregata.utils.b
import com.picacomic.fregata.utils.ComicDownloadState
import com.picacomic.fregata.utils.c
import com.picacomic.fregata.utils.e
import com.picacomic.fregata.utils.f
import com.picacomic.fregata.utils.g
import java.io.File
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response

class ComicDownloadViewModel(application: Application) : AndroidViewModel(application) {
    var comicId by mutableStateOf<String?>(null)
        private set

    var comicTitle by mutableStateOf<String?>(null)
        private set

    var episodeTotal by mutableIntStateOf(0)
        private set

    var episodes by mutableStateOf<List<ComicEpisodeObject>>(emptyList(), neverEqualPolicy())
        private set

    var f2if by mutableStateOf<List<ComicPageObject>>(emptyList())
        private set

    var nm by mutableIntStateOf(1)
        private set

    var nk by mutableStateOf(true)
        private set

    var nu by mutableStateOf(false)
        private set

    var progressText by mutableStateOf("")
        private set

    var episodeProgress by mutableStateOf<Map<String, String>>(emptyMap())
        private set

    var errorEvent by mutableIntStateOf(0)
        private set

    var errorCode by mutableStateOf<Int?>(null)
        private set

    var errorBody by mutableStateOf<String?>(null)
        private set

    var messageEvent by mutableIntStateOf(0)
        private set

    var messageText by mutableStateOf<String?>(null)
        private set

    private var nb: Call<GeneralResponse<ComicEpisodeResponse>>? = null
    private var hZ: Call<GeneralResponse<ComicPagesResponse>>? = null
    private var nt = false

    private val nv = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            if (intent.action != DownloadService.tN) return
            if (intent.getStringExtra("COMIC_ID") != comicId ||
                !ComicDownloadState.isCurrent(comicId, intent.getLongExtra("DOWNLOAD_GENERATION", -1L))) return
            val comicName = intent.getStringExtra("COMIC_NAME").orEmpty()
            val episodeId = intent.getStringExtra("EPISODE_ID").orEmpty()
            if (intent.getBooleanExtra("DOWNLOAD_FAILED", false)) {
                if (b.ay(comicId, episodeId)?.status != 3) return
                refreshDownloadState()
                episodeProgress = episodeProgress - episodeId
                progressText = "下载中断，可重新选择章节重试"
                return
            }
            val episodeTitle = intent.getStringExtra("EPISODE_TITLE").orEmpty()
            val current = intent.getIntExtra("PROGRESS_CURRENT", 0)
            val total = intent.getIntExtra("PROGRESS_TOTAL", 1)
            handleProgress(comicName, episodeId, episodeTitle, current, total)
        }
    }

    fun init(comicId: String, title: String?) {
        if (this.comicId == comicId && episodes.isNotEmpty()) {
            cP()
            refreshDownloadState()
            return
        }
        this.comicId = comicId
        this.comicTitle = title
        episodeTotal = 0
        episodes = emptyList()
        f2if = emptyList()
        nm = 1
        nk = true
        nu = false
        progressText = ""
        episodeProgress = emptyMap()
        recoverAbandonedDownloads(comicId)
        cP()
        bH()
    }

    fun bH() {
        bN()
        try {
            DownloadComicEpisodeObject.listAll(DownloadComicEpisodeObject::class.java).forEach {
                f.D("ComicDownloadFragment", it.toString())
            }
        } catch (_: Exception) {
        }
    }

    fun bN() {
        val targetComicId = comicId ?: return
        if (nu || !nk) return
        nu = true
        nb?.cancel()
        nb = d(getApplication<Application>()).dO().b(e.z(getApplication<Application>()), targetComicId, nm)
        nb?.enqueue(object : Callback<GeneralResponse<ComicEpisodeResponse>> {
            override fun onResponse(
                call: Call<GeneralResponse<ComicEpisodeResponse>>,
                response: Response<GeneralResponse<ComicEpisodeResponse>>
            ) {
                if (comicId != targetComicId) {
                    nu = false
                    return
                }
                if (response.code() == 200) {
                    recoverAbandonedDownloads(targetComicId)
                    val paging = response.body()?.data?.eps
                    val docs = paging?.docs.orEmpty().map { episode ->
                        val dbEpisode = b.ay(targetComicId, episode.episodeId)
                        when (dbEpisode?.status) {
                            1, 2 -> episode.setStatus(1)
                            4 -> episode.setStatus(2)
                            else -> episode.setStatus(0)
                        }
                        episode.setSelected(false)
                        episode
                    }
                    if (paging != null) {
                        episodeTotal = paging.total
                    }
                    episodes = episodes + docs
                    if (episodeTotal > 0 && episodes.size >= episodeTotal) {
                        nk = false
                    }
                    nm += 1
                } else {
                    emitHttpError(response.code(), safeErrorBody(response))
                }
                nu = false
            }

            override fun onFailure(call: Call<GeneralResponse<ComicEpisodeResponse>>, t: Throwable) {
                if (!call.isCanceled) {
                    emitNetworkError()
                }
                nu = false
            }
        })
    }

    fun C(index: Int) {
        if (index !in episodes.indices) return
        refreshDownloadState()
        if (episodes[index].status == 1 || episodes[index].status == 2) {
            return
        }
        episodes[index].setSelected(!episodes[index].isSelected)
        episodes = episodes.toList()
    }

    fun toggleSelectAll() {
        refreshDownloadState()
        val selectableEpisodes = episodes.filter { it.status != 1 && it.status != 2 }
        if (selectableEpisodes.isEmpty()) return
        val shouldSelectAll = selectableEpisodes.any { !it.isSelected }
        episodes.forEach { episode ->
            if (episode.status != 1 && episode.status != 2) {
                episode.setSelected(shouldSelectAll)
            }
        }
        episodes = episodes.toList()
    }

    fun downloadSelected() {
        var selectedCount = 0
        var skippedCount = 0
        episodes.forEachIndexed { index, episode ->
            if (episode.isSelected) {
                if (J(index)) {
                    episode.setStatus(1)
                    selectedCount += 1
                } else {
                    skippedCount += 1
                }
                episode.setSelected(false)
            }
        }
        if (selectedCount > 0) {
            episodes = episodes.toList()
            emitMessage("已加入下载队列")
        } else if (skippedCount > 0) {
            episodes = episodes.toList()
            emitMessage("选中的章节已在下载列表中")
        }
    }

    fun J(index: Int): Boolean {
        synchronized(ComicDownloadState.LOCK) {
            val targetComicId = comicId ?: return false
            val episode = episodes.getOrNull(index) ?: return false
            val episodeId = episode.episodeId ?: return false
            recoverAbandonedDownloads(targetComicId)
            val dbEpisode = b.ay(targetComicId, episodeId)
            if (dbEpisode != null && ComicDownloadState.hasTask(targetComicId, episodeId, dbEpisode.id)) return false
            if (dbEpisode != null && dbEpisode.status != 3) return false
            if (dbEpisode == null) {
                DownloadComicEpisodeObject(targetComicId, episode, 1).save()
            } else {
                dbEpisode.status = 1
                dbEpisode.save()
            }
            b.aw(targetComicId)?.apply {
                downloadStatus = 1
                downloadedAt = System.currentTimeMillis()
                save()
            }
            f.E("ComicDownloadFragment", "Start Download Service")
            val intent = Intent(getApplication<Application>(), DownloadService::class.java).apply {
                putExtra("COMIC_ID", targetComicId)
                putExtra("EPISODE_ID", episodeId)
            }
            DownloadService.startDownload(getApplication<Application>(), intent)
            if (b.ay(targetComicId, episodeId)?.status == 3) {
                refreshDownloadState()
                emitMessage("无法启动下载，请重新选择章节重试")
                return false
            }
            return true
        }
    }

    private fun refreshDownloadState() {
        val targetComicId = comicId ?: return
        recoverAbandonedDownloads(targetComicId)
        episodes.forEach { episode ->
            episode.setStatus(when (b.ay(targetComicId, episode.episodeId)?.status) {
                1, 2 -> 1
                4 -> 2
                else -> 0
            })
        }
        episodes = episodes.toList()
    }

    private fun recoverAbandonedDownloads(targetComicId: String) {
        synchronized(ComicDownloadState.LOCK) {
            val unfinished = DownloadComicEpisodeObject.find(
                DownloadComicEpisodeObject::class.java,
                "comic_id = ? and (status = ? or status = ?)", targetComicId, "1", "2"
            ).orEmpty()
            unfinished.forEach { episode ->
                if (ComicDownloadState.shouldRecover(targetComicId, episode.episodeId, episode.id, episode.status)) {
                    episode.status = 3
                    episode.save()
                }
            }
        }
    }

    fun loadEpisodePages(index: Int, page: Int = 1, reset: Boolean = true) {
        val episodeId = episodes.getOrNull(index)?.episodeId ?: return
        loadEpisodePages(episodeId, page, reset)
    }

    fun loadEpisodePages(episodeId: String, page: Int = 1, reset: Boolean = true) {
        if (episodeId.isBlank()) return
        hZ?.cancel()
        hZ = d(getApplication<Application>()).dO().e(e.z(getApplication<Application>()), episodeId, page)
        hZ?.enqueue(object : Callback<GeneralResponse<ComicPagesResponse>> {
            override fun onResponse(
                call: Call<GeneralResponse<ComicPagesResponse>>,
                response: Response<GeneralResponse<ComicPagesResponse>>
            ) {
                if (response.code() == 200) {
                    val docs = response.body()?.data?.pages?.docs.orEmpty()
                    f2if = if (reset) docs else f2if + docs
                } else {
                    emitHttpError(response.code(), safeErrorBody(response))
                }
            }

            override fun onFailure(call: Call<GeneralResponse<ComicPagesResponse>>, t: Throwable) {
                if (!call.isCanceled) {
                    emitNetworkError()
                }
            }
        })
    }

    fun cO() {
        val targetComicId = comicId ?: return
        synchronized(ComicDownloadState.LOCK) {
            ComicDownloadState.invalidate(targetComicId)
            b.aw(targetComicId)?.apply {
                downloadStatus = 0
                downloadedAt = 0L
                save()
            }
            val downloadedEpisodes = DownloadComicEpisodeObject.find(
                DownloadComicEpisodeObject::class.java, "comic_id = ?", targetComicId
            ).orEmpty()
            val pageRecords = DownloadComicPageObject.find(
                DownloadComicPageObject::class.java, "comic_id = ?", targetComicId
            ).orEmpty()
            val folders = pageRecords.mapNotNull { page ->
                page.storageFolder?.takeIf { it.isNotBlank() }?.let { File(it, page.episodeId) }
            }.toMutableSet()
            downloadedEpisodes.forEach { folders.add(File(c.ec(), it.episodeId)) }
            folders.forEach { g.g(it) }
            downloadedEpisodes.forEach { it.delete() }
            DownloadComicPageObject.deleteAll(DownloadComicPageObject::class.java, "comic_id = ?", targetComicId)
        }
        episodes.forEach {
            it.setSelected(false)
            it.setStatus(0)
        }
        episodes = episodes.toList()
        progressText = ""
        episodeProgress = emptyMap()
        emitMessage("已删除下载")
    }

    fun cP() {
        cQ()
        val filter = IntentFilter().apply {
            addAction(DownloadService.tN)
        }
        LocalBroadcastManager.getInstance(getApplication<Application>()).registerReceiver(nv, filter)
        nt = true
    }

    fun cQ() {
        if (!nt) return
        LocalBroadcastManager.getInstance(getApplication<Application>()).unregisterReceiver(nv)
        nt = false
    }

    fun handleProgress(
        comicName: String,
        episodeId: String,
        episodeTitle: String,
        current: Int,
        total: Int
    ) {
        val targetComicId = comicId ?: return
        val stored = b.ay(targetComicId, episodeId) ?: return
        if (stored.status != 1 && stored.status != 2 && stored.status != 4) {
            refreshDownloadState()
            return
        }
        val index = episodes.indexOfFirst { it.episodeId.equals(episodeId, ignoreCase = true) }
        if (index >= 0) {
            if (stored.status == 4) {
                episodes[index].setStatus(2)
                episodeProgress = episodeProgress - episodeId
                if (episodeTitle.isNotBlank()) {
                    episodes[index].title = episodeTitle
                }
            } else {
                episodes[index].setStatus(1)
                episodeProgress = episodeProgress + (episodeId to "$current/$total")
            }
            episodes = episodes.toList()
        }
        progressText = listOf(comicName, episodeTitle, "$current / $total")
            .filter { it.isNotBlank() }
            .joinToString("\n")
    }

    private fun emitMessage(message: String) {
        messageText = message
        messageEvent += 1
    }

    private fun emitHttpError(code: Int, body: String?) {
        errorCode = code
        errorBody = body
        errorEvent += 1
    }

    private fun emitNetworkError() {
        errorCode = null
        errorBody = null
        errorEvent += 1
    }

    private fun safeErrorBody(response: Response<*>): String? {
        return try {
            response.errorBody()?.string()
        } catch (_: Exception) {
            null
        }
    }

    override fun onCleared() {
        nb?.cancel()
        hZ?.cancel()
        cQ()
        super.onCleared()
    }
}
