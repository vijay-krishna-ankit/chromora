package com.chromora.app.saved

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.chromora.app.data.Wallpaper
import com.chromora.app.data.Purity
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject
import android.content.Context
import android.net.Uri
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import com.google.gson.JsonArray
import com.google.gson.JsonObject

@HiltViewModel
class SavedViewModel @Inject constructor(private val repository: SavedRepository, @ApplicationContext private val context: Context) : ViewModel() {
    private val mutableError = MutableStateFlow<String?>(null)
    val error = mutableError.asStateFlow()
    val favorites = repository.favorites.catch { mutableError.value = "Couldn't load local favorites."; emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val collections = repository.collections.catch { mutableError.value = "Couldn't load local collections."; emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    fun items(id: String) = repository.collectionItems(id)
    private fun change(block: suspend () -> Unit) { viewModelScope.launch {
        try { block(); mutableError.value = null } catch (e: kotlinx.coroutines.CancellationException) { throw e }
        catch (_: Exception) { mutableError.value = "Couldn't update the local collection. Please try again." }
    } }
    fun createCollection(name: String) { if (name.trim().length in 1..50) change { repository.createCollection(name) } }
    fun renameCollection(id: String, name: String) { if (name.trim().length in 1..50) change { repository.renameCollection(id, name) } }
    fun deleteCollection(id: String) = change { repository.deleteCollection(id) }
    fun moveCollection(id: String, direction: Int) = change { repository.reorderCollection(id, direction) }
    fun addToCollection(id: String, item: Wallpaper) = change { repository.addCollectionItem(id, item) }
    fun removeFromCollection(id: String, wallpaperId: String) = change { repository.removeCollectionItem(id, wallpaperId) }
    fun exportCollection(uri: Uri, collection: LocalCollectionEntity) = change {
        require(uri.scheme == "content")
        val wallpapers = repository.collectionItems(collection.id).first()
        val json = JsonObject().apply {
            addProperty("version", 1); addProperty("name", collection.name); addProperty("storage", "local")
            add("wallpapers", JsonArray().apply { wallpapers.forEach { wallpaper -> add(JsonObject().apply {
                addProperty("id", wallpaper.id); addProperty("purity", wallpaper.purity.name.lowercase())
                addProperty("width", wallpaper.width); addProperty("height", wallpaper.height)
            }) } })
        }.toString()
        withContext(Dispatchers.IO) { (context.contentResolver.openOutputStream(uri, "wt") ?: error("Cannot open document")).use { it.write(json.toByteArray(Charsets.UTF_8)) } }
    }
    fun toggle(item: Wallpaper) { viewModelScope.launch {
        try { repository.toggle(item); mutableError.value = null }
        catch (e: kotlinx.coroutines.CancellationException) { throw e }
        catch (_: Exception) { mutableError.value = "Couldn't update local favorites. Please try again." }
    } }
    fun addFavorite(item: Wallpaper) = change { repository.add(item) }
    fun setFavoriteRating(id: String, purity: Purity, onComplete: (Boolean) -> Unit = {}) { viewModelScope.launch {
        try { repository.setFavoriteRating(id, purity); mutableError.value = null; onComplete(true) }
        catch (e: kotlinx.coroutines.CancellationException) { throw e }
        catch (_: Exception) { mutableError.value = "Could not save the rating. Please try again."; onComplete(false) }
    } }
}
