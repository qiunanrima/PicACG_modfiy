package com.picacomic.fregata.compose.viewmodels

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import com.picacomic.fregata.b.d
import com.picacomic.fregata.c.c
import com.picacomic.fregata.objects.CategoryObject
import com.picacomic.fregata.objects.ComicListObject
import com.picacomic.fregata.objects.databaseTable.DbComicDetailObject
import com.picacomic.fregata.objects.databaseTable.DbComicViewRecordObject
import com.picacomic.fregata.objects.databaseTable.DownloadComicEpisodeObject
import com.picacomic.fregata.objects.databaseTable.DownloadComicPageObject
import com.picacomic.fregata.objects.requests.SortingBody
import com.picacomic.fregata.objects.responses.ComicRandomListResponse
import com.picacomic.fregata.objects.responses.DataClass.ComicListResponse.ComicListResponse
import com.picacomic.fregata.objects.responses.GeneralResponse
import com.picacomic.fregata.utils.e
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response

private data class ComicListRequest(
    val category: String? = null,
    val keywords: String? = null,
    val tags: String? = null,
    val author: String? = null,
    val finished: String? = null,
    val sorting: String? = null,
    val translate: String? = null,
    val creatorId: String? = null,
    val creatorName: String? = null
) {
    fun requestKey(): String {
        return listOf(
            category,
            keywords,
            tags,
            author,
            finished,
            sorting,
            translate,
            creatorId,
            creatorName
        ).joinToString("|") { it.orEmpty() }
    }
}

class ComicListViewModel(application: Application) : AndroidViewModel(application) {
    companion object {
        private const val DEFAULT_PAGE_LIMIT = 40
        private const val FILTER_COUNT = 8
        private const val MAX_CONSECUTIVE_EMPTY_PAGES = 3
    }

    var comics by mutableStateOf<List<ComicListObject>>(emptyList())
        private set

    suspend fun lastViewedTimes(items: List<ComicListObject>): Map<String, Long> = withContext(Dispatchers.IO) {
        val latest = mutableMapOf<String, Long>()
        val ids = items.mapNotNull { it.comicId?.takeIf(String::isNotBlank) }.distinct()
        for (batch in ids.chunked(500)) {
            val placeholders = batch.joinToString(",") { "?" }
            val records = DbComicViewRecordObject.find(
                DbComicViewRecordObject::class.java,
                "last_view_timestamp > 0 AND comic_id IN ($placeholders)",
                *batch.toTypedArray(),
            )
            for (record in records.orEmpty().filterIsInstance<DbComicViewRecordObject>()) {
                latest[record.comicId] = maxOf(latest[record.comicId] ?: 0L, record.lastViewTimestamp)
            }
        }
        latest
    }

    var isLoading by mutableStateOf(false)
        private set

    var title by mutableStateOf<String?>(null)
        private set

    var page by mutableIntStateOf(1)
        private set

    var totalPage by mutableIntStateOf(1)
        private set

    var pageLimit by mutableIntStateOf(DEFAULT_PAGE_LIMIT)
        private set

    var firstLoadedPage by mutableIntStateOf(1)
        private set

    var hasMore by mutableStateOf(true)
        private set

    var requiresLoadMoreAction by mutableStateOf(false)
        private set

    var loadFailed by mutableStateOf(false)
        private set

    var favouriteSortingIndex by mutableIntStateOf(0)
        private set

    var advancedSortingIndex by mutableIntStateOf(0)
        private set

    var filterStates by mutableStateOf(List(FILTER_COUNT) { false })
        private set

    var customBlockedWords by mutableStateOf<List<String>>(emptyList())
        private set

    var advancedCategoryTitles by mutableStateOf<List<String>>(emptyList())
        private set

    var advancedCategorySelections by mutableStateOf<List<Boolean>>(emptyList())
        private set

    var selectedAdvancedCategories by mutableStateOf<List<String>>(emptyList())
        private set

    var errorEvent by mutableIntStateOf(0)
        private set

    var errorCode by mutableStateOf<Int?>(null)
        private set

    var errorBody by mutableStateOf<String?>(null)
        private set

    var messageEvent by mutableIntStateOf(0)
        private set

    var messageRes by mutableStateOf<Int?>(null)
        private set

    var downloadingProgressText by mutableStateOf<Map<String, String>>(emptyMap())
        private set

    private var currentCall: Call<*>? = null
    private var requestKey: String? = null
    private var currentRequest: ComicListRequest? = null
    private val loadedPages = sortedMapOf<Int, List<ComicListObject>>()
    private val locations = mutableMapOf<ComicListObject, Pair<Int, Int>>()
    private var consecutiveEmptyPages = 0
    private var pendingPage: Pair<Int, Boolean>? = null
    var jumpEvent by mutableIntStateOf(0)
        private set

    fun comicPage(comic: ComicListObject) = locations[comic]?.first ?: 1

    fun comicKey(comic: ComicListObject, index: Int): String {
        val location = locations[comic]
        return "comic_${location?.first ?: 1}_${location?.second ?: index}_${comic.comicId.orEmpty()}"
    }

    private fun acceptPage(number: Int, items: List<ComicListObject>, replace: Boolean) {
        if (replace) {
            loadedPages.clear()
            locations.clear()
        }
        loadedPages[number] = items
        items.forEachIndexed { index, comic -> locations[comic] = number to index }
        comics = loadedPages.values.flatten()
        firstLoadedPage = loadedPages.firstKey()
        page = loadedPages.lastKey() + 1
        hasMore = page <= totalPage
        consecutiveEmptyPages = if (items.isEmpty()) consecutiveEmptyPages + 1 else 0
        requiresLoadMoreAction = hasMore && consecutiveEmptyPages >= MAX_CONSECUTIVE_EMPTY_PAGES
        if (replace) jumpEvent++
    }

    fun init(
        category: String? = null,
        keywords: String? = null,
        tags: String? = null,
        author: String? = null,
        finished: String? = null,
        sorting: String? = null,
        translate: String? = null,
        creatorId: String? = null,
        creatorName: String? = null
    ) {
        val newRequest = ComicListRequest(
            category = category,
            keywords = keywords,
            tags = tags,
            author = author,
            finished = finished,
            sorting = sorting,
            translate = translate,
            creatorId = creatorId,
            creatorName = creatorName
        )
        val newRequestKey = newRequest.requestKey()

        if (requestKey != newRequestKey) {
            currentRequest = newRequest
            favouriteSortingIndex = c.uQ.indexOfFirst { it.equals(newRequest.sorting, true) }
                .takeIf { it >= 0 } ?: 0
            advancedSortingIndex = c.uR.indexOfFirst { it.equals(newRequest.sorting, true) }
                .takeIf { it >= 0 } ?: 0
            resetState()
            requestKey = newRequestKey
        } else if (currentRequest == null) {
            currentRequest = newRequest
        }

        refreshPreferenceState()
        title = buildTitle(currentRequest ?: newRequest)
        if (comics.isEmpty()) {
            loadData()
        }
    }

    fun loadData(
        category: String? = null,
        keywords: String? = null,
        tags: String? = null,
        author: String? = null,
        finished: String? = null,
        sorting: String? = null,
        translate: String? = null,
        creatorId: String? = null
    ) {
        val request = if (
            category != null || keywords != null || tags != null || author != null ||
            finished != null || sorting != null || translate != null || creatorId != null
        ) {
            ComicListRequest(
                category = category ?: currentRequest?.category,
                keywords = keywords ?: currentRequest?.keywords,
                tags = tags ?: currentRequest?.tags,
                author = author ?: currentRequest?.author,
                finished = finished ?: currentRequest?.finished,
                sorting = sorting ?: currentRequest?.sorting,
                translate = translate ?: currentRequest?.translate,
                creatorId = creatorId ?: currentRequest?.creatorId,
                creatorName = currentRequest?.creatorName
            )
        } else {
            currentRequest
        } ?: return

        if (request.requestKey() != requestKey) {
            currentRequest = request
            requestKey = request.requestKey()
            resetState()
        }

        if (isLoading || !hasMore || requiresLoadMoreAction || loadFailed) return
        requestPage(request, page)
    }

    fun continueLoading() {
        if (isLoading) return
        consecutiveEmptyPages = 0
        requiresLoadMoreAction = false
        loadFailed = false
        val retry = pendingPage
        val request = currentRequest ?: return
        if (retry != null) requestPage(request, retry.first, retry.second) else loadData()
    }

    private fun completePageLoad(success: Boolean) {
        isLoading = false
        loadFailed = !success
        if (success) pendingPage = null
        // Scan only a bounded batch when filters leave no rows to scroll through.
        if (success && comics.isEmpty() && hasMore && !requiresLoadMoreAction) {
            currentRequest?.let { requestPage(it, page) }
        }
    }

    private fun requestPage(request: ComicListRequest, number: Int, replace: Boolean = false) {
        if (isLoading) return
        pendingPage = number to replace
        when (request.category) {
            "CATEGORY_RANDOM" -> fetchRandom()
            "CATEGORY_RECENT_VIEW" -> loadRecentView(number, replace)
            "CATEGORY_DOWNLOADING" -> loadDownloading(number, replace)
            "CATEGORY_DOWNLOADED" -> loadDownloaded(number, replace)
            "CATEGORY_USER_FAVOURITE" -> fetchRemote(request, number, replace, favourite = true)
            else -> fetchRemote(request, number, replace, favourite = false)
        }
    }

    fun refresh() {
        resetState()
        loadData()
    }

    fun jumpToPage(targetPage: Int) {
        if (isLoading) return
        val request = currentRequest ?: return
        consecutiveEmptyPages = 0
        requiresLoadMoreAction = false
        loadFailed = false
        requestPage(request, targetPage.coerceIn(1, totalPage.coerceAtLeast(1)), replace = true)
    }

    fun loadPreviousPage() {
        val request = currentRequest ?: return
        if (firstLoadedPage > 1) requestPage(request, firstLoadedPage - 1)
    }

    fun clearRecentView() {
        DbComicViewRecordObject.deleteAll(DbComicViewRecordObject::class.java)
        emitMessage(com.picacomic.fregata.R.string.alert_clear_all_recent_success)
        if (currentRequest?.category == "CATEGORY_RECENT_VIEW") {
            resetState()
            loadData()
        }
    }

    fun setFavouriteSorting(index: Int) {
        favouriteSortingIndex = index.coerceIn(c.uQ.indices)
        currentRequest = currentRequest?.copy(sorting = c.uQ[favouriteSortingIndex])
        requestKey = currentRequest?.requestKey()
        resetState()
        loadData()
    }

    fun setAdvancedSorting(index: Int) {
        advancedSortingIndex = index.coerceIn(c.uR.indices)
        currentRequest = currentRequest?.copy(sorting = c.uR[advancedSortingIndex])
        requestKey = currentRequest?.requestKey()
        resetState()
        loadData()
    }

    fun applyAdvancedCategorySelection(selections: BooleanArray) {
        advancedCategorySelections = advancedCategoryTitles.indices.map { selections.getOrElse(it) { false } }
        selectedAdvancedCategories = advancedCategoryTitles.filterIndexed { index, _ ->
            advancedCategorySelections[index]
        }
        resetState()
        loadData()
    }

    fun toggleFilter(index: Int): Boolean {
        if (index !in filterStates.indices) return false
        val updated = filterStates.toMutableList()
        updated[index] = !updated[index]
        filterStates = updated
        e.a(getApplication<Application>(), index, updated[index])
        resetState()
        loadData()
        return updated[index]
    }

    fun addCustomBlockedWord(value: String) {
        val words = value.split(',', '\n', '\r')
            .map { it.trim() }.filter { it.isNotEmpty() }
        if (words.isEmpty()) return
        val updated = (customBlockedWords + words).distinctBy { it.lowercase() }
        customBlockedWords = updated
        e.setComicCustomBlockWords(getApplication(), updated.joinToString("\n"))
        resetState()
        loadData()
    }

    fun removeCustomBlockedWord(value: String) {
        customBlockedWords = customBlockedWords.filterNot { it.equals(value, true) }
        e.setComicCustomBlockWords(getApplication(), customBlockedWords.joinToString("\n"))
        resetState()
        loadData()
    }

    private fun fetchRemote(request: ComicListRequest, number: Int, replace: Boolean, favourite: Boolean) {
        isLoading = true

        val context = getApplication<Application>()
        val api = d(context).dO()
        val auth = e.z(context)

        @Suppress("UNCHECKED_CAST")
        val call = when {
            !request.keywords.isNullOrBlank() -> {
                api.a(
                    auth,
                    number,
                    SortingBody(
                        request.keywords,
                        request.sorting ?: c.uR[advancedSortingIndex],
                        ArrayList(selectedAdvancedCategories)
                    )
                ) as Call<*>
            }

            favourite -> {
                api.a(auth, c.uQ[favouriteSortingIndex], number) as Call<*>
            }

            else -> {
                api.a(
                    auth,
                    number,
                    request.category,
                    request.tags,
                    request.author,
                    request.finished,
                    request.sorting ?: c.uR[advancedSortingIndex],
                    request.translate,
                    request.creatorId
                ) as Call<*>
            }
        }

        currentCall = call
        (call as Call<GeneralResponse<ComicListResponse>>).enqueue(object : Callback<GeneralResponse<ComicListResponse>> {
            override fun onResponse(
                call: Call<GeneralResponse<ComicListResponse>>,
                response: Response<GeneralResponse<ComicListResponse>>
            ) {
                if (call.isCanceled || call !== currentCall) return
                if (response.code() == 200) {
                    val paging = response.body()?.data?.comics
                    if (paging == null) {
                        emitNetworkError()
                        completePageLoad(false)
                        return
                    }
                    val docs = (paging?.docs ?: emptyList()).filterNot(::isComicBlocked)
                    pageLimit = paging?.limit ?: pageLimit
                    totalPage = paging?.pages ?: 1
                    acceptPage(paging?.page ?: number, docs, replace)
                } else {
                    emitHttpError(response.code(), safeErrorBody(response))
                }
                completePageLoad(response.code() == 200)
            }

            override fun onFailure(call: Call<GeneralResponse<ComicListResponse>>, t: Throwable) {
                if (call.isCanceled || call !== currentCall) return
                emitNetworkError()
                completePageLoad(false)
            }
        })
    }

    private fun fetchRandom() {
        isLoading = true

        val context = getApplication<Application>()
        val api = d(context).dO()
        val auth = e.z(context)

        val call = api.ao(auth)
        currentCall = call
        call.enqueue(object : Callback<GeneralResponse<ComicRandomListResponse>> {
            override fun onResponse(
                call: Call<GeneralResponse<ComicRandomListResponse>>,
                response: Response<GeneralResponse<ComicRandomListResponse>>
            ) {
                if (call.isCanceled || call !== currentCall) return
                if (response.code() == 200) {
                    comics = (response.body()?.data?.comics ?: emptyList()).filterNot(::isComicBlocked)
                    hasMore = false
                    totalPage = 1
                    page = 2
                } else {
                    emitHttpError(response.code(), safeErrorBody(response))
                }
                completePageLoad(response.code() == 200)
            }

            override fun onFailure(call: Call<GeneralResponse<ComicRandomListResponse>>, t: Throwable) {
                if (call.isCanceled || call !== currentCall) return
                emitNetworkError()
                completePageLoad(false)
            }
        })
    }

    private fun loadRecentView(number: Int, replace: Boolean) {
        isLoading = true
        var succeeded = false
        try {
            val records = DbComicViewRecordObject.findWithQuery(
                DbComicViewRecordObject::class.java,
                "SELECT * FROM db_comic_view_record_object WHERE last_view_timestamp > 0 ORDER BY last_view_timestamp DESC LIMIT ? OFFSET ?",
                pageLimit.toString(),
                ((number - 1L) * pageLimit).toString()
            ) ?: emptyList()
            val loaded = ArrayList<ComicListObject>()
            records.forEach { raw ->
                val record = raw as? DbComicViewRecordObject ?: return@forEach
                val detailRecords = DbComicDetailObject.find(
                    DbComicDetailObject::class.java,
                    "comic_id = ?",
                    record.comicId
                ) ?: emptyList<Any>()
                val detail = detailRecords.firstOrNull() as? DbComicDetailObject
                if (detail != null) {
                    loaded.add(ComicListObject(detail))
                }
            }

            val totalCount = DbComicViewRecordObject.count<DbComicViewRecordObject>(
                DbComicViewRecordObject::class.java,
                "last_view_timestamp > ?",
                arrayOf("0")
            )
            totalPage = totalPagesFromCount(totalCount)
            val filtered = loaded.filterNot(::isComicBlocked)
            acceptPage(number, filtered, replace)
            succeeded = true
        } catch (_: Exception) {
            emitNetworkError()
        }
        completePageLoad(succeeded)
    }

    private fun loadDownloaded(number: Int, replace: Boolean) {
        isLoading = true
        var succeeded = false
        try {
            val records = DbComicDetailObject.findWithQuery(
                DbComicDetailObject::class.java,
                "SELECT * FROM db_comic_detail_object WHERE download_status = 4 ORDER BY downloaded_at DESC LIMIT ? OFFSET ?",
                pageLimit.toString(),
                ((number - 1L) * pageLimit).toString()
            ) ?: emptyList<Any>()
            val loaded = records.mapNotNull { raw ->
                (raw as? DbComicDetailObject)?.let { ComicListObject(it) }
            }
            val totalCount = DbComicDetailObject.count<DbComicDetailObject>(
                DbComicDetailObject::class.java,
                "download_status = 4",
                null
            )
            totalPage = totalPagesFromCount(totalCount)
            val filtered = loaded.filterNot(::isComicBlocked)
            acceptPage(number, filtered, replace)
            succeeded = true
        } catch (_: Exception) {
            emitNetworkError()
        }
        completePageLoad(succeeded)
    }

    private fun loadDownloading(number: Int, replace: Boolean) {
        isLoading = true
        var succeeded = false
        try {
            val records = DbComicDetailObject.findWithQuery(
                DbComicDetailObject::class.java,
                "SELECT * FROM db_comic_detail_object WHERE download_status > 0 AND download_status < 4 ORDER BY downloaded_at DESC LIMIT ? OFFSET ?",
                pageLimit.toString(),
                ((number - 1L) * pageLimit).toString()
            ) ?: emptyList<Any>()
            val loaded = records.mapNotNull { raw ->
                (raw as? DbComicDetailObject)?.let { ComicListObject(it) }
            }
            val loadedProgress = loaded.mapNotNull { comic ->
                val comicId = comic.comicId ?: return@mapNotNull null
                comicId to buildDownloadingProgressText(comicId)
            }.toMap()
            val totalCount = DbComicDetailObject.count<DbComicDetailObject>(
                DbComicDetailObject::class.java,
                "download_status > 0 AND download_status < 4",
                null
            )
            totalPage = totalPagesFromCount(totalCount)
            val filtered = loaded.filterNot(::isComicBlocked)
            downloadingProgressText = if (replace) {
                loadedProgress
            } else {
                downloadingProgressText + loadedProgress
            }
            acceptPage(number, filtered, replace)
            succeeded = true
        } catch (_: Exception) {
            emitNetworkError()
        }
        completePageLoad(succeeded)
    }

    private fun resetState() {
        pendingPage = null
        currentCall?.cancel()
        comics = emptyList()
        downloadingProgressText = emptyMap()
        page = 1
        totalPage = 1
        pageLimit = DEFAULT_PAGE_LIMIT
        firstLoadedPage = 1
        loadedPages.clear()
        locations.clear()
        hasMore = true
        consecutiveEmptyPages = 0
        requiresLoadMoreAction = false
        loadFailed = false
        isLoading = false
    }

    private fun refreshPreferenceState() {
        val appContext = getApplication<Application>()
        filterStates = List(FILTER_COUNT) { index -> e.d(appContext, index) }
        customBlockedWords = e.getComicCustomBlockWords(appContext)
            .split('\n', ',', ';').map { it.trim() }.filter { it.isNotEmpty() }
            .distinctBy { it.lowercase() }

        val categoriesJson = e.D(appContext)
        if (!categoriesJson.isNullOrBlank()) {
            try {
                val type = object : TypeToken<List<CategoryObject>>() {}.type
                val parsed: List<CategoryObject> = Gson().fromJson(categoriesJson, type) ?: emptyList()
                advancedCategoryTitles = parsed.mapNotNull { it.title }
                if (advancedCategorySelections.size != advancedCategoryTitles.size) {
                    advancedCategorySelections = List(advancedCategoryTitles.size) { false }
                }
            } catch (_: Exception) {
                advancedCategoryTitles = emptyList()
                advancedCategorySelections = emptyList()
            }
        } else {
            advancedCategoryTitles = emptyList()
            advancedCategorySelections = emptyList()
        }
        selectedAdvancedCategories = advancedCategorySelections.mapIndexedNotNull { index, selected ->
            if (selected) advancedCategoryTitles.getOrNull(index) else null
        }
    }

    private fun isComicBlocked(comic: ComicListObject): Boolean {
        val text = listOf(comic.title, comic.author).plus(comic.categories.orEmpty())
            .filterNotNull().joinToString(" ").lowercase()
        val aliases = arrayOf(
            listOf("禁书", "禁書", "forbidden"),
            listOf("生肉", "日文", "japanese"),
            listOf("耽美", "bl"),
            listOf("重口", "heavy"),
            listOf("纯爱", "純愛", "pure love"),
            listOf("伪娘", "偽娘", "fake girl"),
            listOf("扶她", "扶他", "futari"),
            listOf("webtoon")
        )
        val builtInBlocked = filterStates.withIndex().any { (index, enabled) ->
            enabled && aliases[index].any { text.contains(it) }
        }
        return builtInBlocked || customBlockedWords.any { text.contains(it.lowercase()) }
    }

    private fun buildTitle(request: ComicListRequest): String {
        val appContext = getApplication<Application>()
        return when {
            !request.keywords.isNullOrBlank() -> appContext.getString(com.picacomic.fregata.R.string.title_search) + request.keywords
            !request.tags.isNullOrBlank() -> appContext.getString(com.picacomic.fregata.R.string.title_search) + request.tags
            !request.author.isNullOrBlank() -> appContext.getString(com.picacomic.fregata.R.string.title_search) + request.author
            !request.translate.isNullOrBlank() -> appContext.getString(com.picacomic.fregata.R.string.title_search) + request.translate
            !request.creatorName.isNullOrBlank() -> appContext.getString(com.picacomic.fregata.R.string.title_search) + request.creatorName
            request.category == "CATEGORY_USER_FAVOURITE" -> appContext.getString(com.picacomic.fregata.R.string.bookmarked)
            request.category == "CATEGORY_RECENT_VIEW" -> appContext.getString(com.picacomic.fregata.R.string.recent_view)
            request.category == "CATEGORY_DOWNLOADING" -> "正在下载"
            request.category == "CATEGORY_DOWNLOADED" -> appContext.getString(com.picacomic.fregata.R.string.downloaded)
            request.category == "CATEGORY_RANDOM" -> appContext.getString(com.picacomic.fregata.R.string.category_title_random)
            !request.category.isNullOrBlank() -> request.category
            request.sorting.equals("dd", ignoreCase = true) -> appContext.getString(com.picacomic.fregata.R.string.category_title_latest)
            else -> appContext.getString(com.picacomic.fregata.R.string.title_search)
        }
    }

    private fun totalPagesFromCount(totalCount: Long): Int {
        if (totalCount <= 0L) return 1
        val pageCount = totalCount / pageLimit + if (totalCount % pageLimit == 0L) 0 else 1
        return pageCount.toInt().coerceAtLeast(1)
    }

    private fun buildDownloadingProgressText(comicId: String): String {
        val episodes = try {
            DownloadComicEpisodeObject.find(
                DownloadComicEpisodeObject::class.java,
                "comic_id = ?",
                comicId,
            ) ?: emptyList<Any>()
        } catch (_: Exception) {
            emptyList<Any>()
        }
        val episodeObjects = episodes.mapNotNull { it as? DownloadComicEpisodeObject }
        val downloadedPages = try {
            DownloadComicPageObject.count<DownloadComicPageObject>(
                DownloadComicPageObject::class.java,
                "comic_id = ?",
                arrayOf(comicId),
            )
        } catch (_: Exception) {
            0L
        }
        val totalPages = episodeObjects.sumOf { it.total.coerceAtLeast(0) }
        val downloadedEpisodes = episodeObjects.count { it.status == 4 }
        return if (totalPages > 0) {
            "正在下载 $downloadedPages/$totalPages 页 · $downloadedEpisodes/${episodeObjects.size} 话"
        } else {
            "正在下载 $downloadedPages 页 · $downloadedEpisodes/${episodeObjects.size} 话"
        }
    }

    private fun emitMessage(message: Int) {
        messageRes = message
        messageEvent++
    }

    private fun emitHttpError(code: Int, body: String?) {
        errorCode = code
        errorBody = body
        errorEvent++
    }

    private fun emitNetworkError() {
        errorCode = null
        errorBody = null
        errorEvent++
    }

    private fun safeErrorBody(response: Response<*>): String? {
        return try {
            response.errorBody()?.string()
        } catch (_: Exception) {
            null
        }
    }

    override fun onCleared() {
        currentCall?.cancel()
        super.onCleared()
    }
}
