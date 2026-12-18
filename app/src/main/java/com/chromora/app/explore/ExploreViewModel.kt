package com.chromora.app.explore

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.chromora.app.data.*
import com.chromora.app.settings.SettingsRepository
import com.chromora.app.saved.SavedRepository
import kotlinx.coroutines.flow.first
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.launch
import javax.inject.Inject
import com.google.gson.Gson

data class ExploreState(val filters: Filters = Filters(), val items: List<Wallpaper> = emptyList(), val page: Int = 0, val lastPage: Int = 1,
    val loading: Boolean = false, val refreshing: Boolean = false, val refreshFailed: Boolean = false, val offlineCached: Boolean = false,
    val queryActive: Boolean = false, val error: String? = null, val generation: Int = 0, val title: String = "Latest wallpapers · SFW")

@HiltViewModel
class ExploreViewModel @Inject constructor(private val repository: WallhavenRepository, private val saved: SavedStateHandle, private val settings: SettingsRepository,
    private val library: SavedRepository) : ViewModel() {
    private val mutable = MutableStateFlow(ExploreState())
    val state = mutable.asStateFlow()
    val history = library.history.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    private val mutableHistoryError = MutableStateFlow<String?>(null)
    val historyError = mutableHistoryError.asStateFlow()
    private var job: Job? = null
    private var query: String? = saved["active_query"]
    private var idLookup = saved["active_id_lookup"] ?: false
    private var seed: String? = null
    var filters = Filters(); private set
    init { viewModelScope.launch {
        val restored = runCatching { saved.get<String>("active_filters")?.let { Gson().fromJson(it, Filters::class.java) } }.getOrNull()
            ?.takeIf { runCatching { it.validate() == null }.getOrDefault(false) }
        filters = restored ?: settings.settings.first().defaultFilters
        mutable.update { it.copy(filters = filters, queryActive = query != null, title = saved["active_title"] ?: it.title) }
        loadNext()
    } }
    fun draft(mode: SearchMode): String = saved["draft_${mode.name}"] ?: ""
    fun saveDraft(mode: SearchMode, value: String) { saved["draft_${mode.name}"] = value }
    fun clearSearchDraft() { SearchMode.entries.forEach { saveDraft(it, "") } }
    fun search(mode: SearchMode, input: String, selectedFilters: Filters? = null): String? {
        selectedFilters?.validate()?.let { return it }
        val q = try { QueryEncoder.build(mode, input) } catch (e: IllegalArgumentException) { return e.message }
        if (selectedFilters != null) filters = selectedFilters
        saveDraft(mode, input)
        query = q; idLookup = mode == SearchMode.ID
        reset("${mode.label}: ${input.trim()}")
        viewModelScope.launch { try { library.recordHistory(mode.name, input) } catch (e: CancellationException) { throw e } catch (_: Exception) { mutableHistoryError.value = "Could not save search history." } }
        return null
    }
    fun deleteHistory(id: String) { viewModelScope.launch { try { library.deleteHistory(id); mutableHistoryError.value = null } catch (e: CancellationException) { throw e } catch (_: Exception) { mutableHistoryError.value = "Could not remove recent search." } } }
    fun clearHistory() { viewModelScope.launch { try { library.clearHistory(); mutableHistoryError.value = null } catch (e: CancellationException) { throw e } catch (_: Exception) { mutableHistoryError.value = "Could not clear search history." } } }
    fun searchTag(tag: WallpaperTag) {
        val tagId = tag.id ?: return
        query = "id:$tagId"; idLookup = false
        reset("Tag: ${tag.name}")
    }
    fun explore() { viewModelScope.launch { filters = settings.settings.first().defaultFilters; query = null; idLookup = false; reset("Latest wallpapers · SFW") } }
    fun clearSearch() { clearSearchDraft(); query = null; idLookup = false; reset("Latest wallpapers") }
    fun applyFilters(value: Filters, clearQuery: Boolean = false): String? {
        value.validate()?.let { return it }
        filters = value
        if (clearQuery) { query = null; idLookup = false }
        reset(if (clearQuery) "Latest wallpapers" else mutable.value.title)
        return null
    }
    private fun reset(title: String) {
        saved["active_query"] = query
        saved["active_id_lookup"] = idLookup
        saved["active_filters"] = Gson().toJson(filters)
        saved["active_title"] = title
        job?.cancel(); seed = null; mutable.value = ExploreState(filters = filters, title = title, queryActive = query != null, generation = mutable.value.generation + 1); loadNext()
    }
    fun removeNsfw() { if (filters.nsfw) { filters = filters.withoutNsfw(); reset(mutable.value.title) } }
    fun refresh() {
        if (mutable.value.refreshing) return
        job?.cancel()
        val requestedFilters = filters
        val requestedQuery = query
        val requestedIdLookup = idLookup
        mutable.update { it.copy(loading = false, refreshing = true, refreshFailed = false, error = null) }
        job = viewModelScope.launch {
            try {
                val result = if (requestedIdLookup) repository.detail(requestedQuery!!) else repository.search(1, requestedQuery, requestedFilters, null)
                seed = if (requestedFilters.sorting == "random") result.seed else null
                mutable.update { it.copy(items = result.items.distinctBy { wallpaper -> wallpaper.id }, page = result.currentPage,
                    lastPage = result.lastPage, refreshing = false, offlineCached = false, generation = it.generation + 1) }
                if (requestedQuery == null && requestedFilters.purityBits() == "100") try { library.cacheHome(requestedFilters.toString(), result.items, replace = true) } catch (e: CancellationException) { throw e } catch (_: Exception) { }
            } catch (e: CancellationException) { throw e }
              catch (e: Exception) {
                val cached = if (e is java.io.IOException && requestedQuery == null && requestedFilters.purityBits() == "100")
                    try { library.cachedHome(requestedFilters.toString()) } catch (cancelled: CancellationException) { throw cancelled } catch (_: Exception) { emptyList() } else emptyList()
                if (cached.isNotEmpty()) mutable.update { it.copy(items = cached, page = 1, lastPage = 1, refreshing = false, refreshFailed = false, offlineCached = true, error = null) }
                else mutable.update { it.copy(refreshing = false, refreshFailed = true, offlineCached = it.items.isNotEmpty(), error = if (it.items.isEmpty()) friendlyError(e) else null) }
              }
        }
    }
    fun loadNext() {
        val state = mutable.value
        if (state.loading || state.refreshing || state.page >= state.lastPage) return
        val requestedFilters = filters
        val requestedQuery = query
        val requestedIdLookup = idLookup
        mutable.update { it.copy(loading = true, error = null) }
        job = viewModelScope.launch {
            try {
                val result = if (requestedIdLookup) repository.detail(requestedQuery!!) else repository.search(state.page + 1, requestedQuery, requestedFilters, seed)
                if (requestedFilters.sorting == "random") seed = result.seed ?: seed
                mutable.update { old -> old.copy(items = (old.items + result.items).distinctBy { it.id }, page = result.currentPage, lastPage = result.lastPage, loading = false) }
                if (requestedQuery == null && requestedFilters.purityBits() == "100") try { library.cacheHome(requestedFilters.toString(), result.items, replace = state.page == 0) } catch (e: CancellationException) { throw e } catch (_: Exception) { }
            } catch (e: CancellationException) { throw e }
              catch (e: Exception) {
                val cached = if (e is java.io.IOException && state.page == 0 && requestedQuery == null && requestedFilters.purityBits() == "100")
                    try { library.cachedHome(requestedFilters.toString()) } catch (cancelled: CancellationException) { throw cancelled } catch (_: Exception) { emptyList() } else emptyList()
                if (cached.isNotEmpty()) mutable.update { it.copy(items = cached, page = 1, lastPage = 1, loading = false, offlineCached = true, error = null) }
                else mutable.update { it.copy(loading = false, error = friendlyError(e)) }
              }
        }
    }
}




