package com.ae.apps.stickerapp

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/** A pack on screen, with whether WhatsApp already has it */
data class PackItem(val pack: StickerPack, val addedToWhatsApp: Boolean)

sealed interface ScreenState<out T> {
    data object Loading : ScreenState<Nothing>
    data class Loaded<T>(val value: T) : ScreenState<T>
    data class Error(val message: String) : ScreenState<Nothing>
}

/**
 * Loads [T] with [loader] on every [refresh]; screens call refresh in onResume so the "added"
 * state is current after the user returns from WhatsApp.
 */
abstract class RefreshingViewModel<T>(application: Application) : AndroidViewModel(application) {
    protected val repository: StickerPackRepository = (application as StickerApp).repository

    private val mutableState = MutableStateFlow<ScreenState<T>>(ScreenState.Loading)
    val state: StateFlow<ScreenState<T>> = mutableState.asStateFlow()
    private var refreshJob: Job? = null

    protected abstract suspend fun loader(): T

    fun refresh() {
        refreshJob?.cancel()
        refreshJob = viewModelScope.launch {
            mutableState.value = try {
                ScreenState.Loaded(loader())
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "error loading sticker packs", e)
                ScreenState.Error(e.message ?: e.javaClass.simpleName)
            }
        }
    }

    private companion object {
        const val TAG = "StickerPacks"
    }
}

class StickerPackListViewModel(application: Application) : RefreshingViewModel<List<PackItem>>(application) {
    override suspend fun loader(): List<PackItem> =
        repository.packs().map { PackItem(it, repository.isAddedToWhatsApp(it.identifier)) }
}

class StickerPackDetailsViewModel(
    application: Application,
    savedStateHandle: SavedStateHandle,
) : RefreshingViewModel<PackItem>(application) {
    private val packId: String = checkNotNull(savedStateHandle[BaseActivity.EXTRA_STICKER_PACK_ID]) {
        "${BaseActivity.EXTRA_STICKER_PACK_ID} extra is missing"
    }

    override suspend fun loader(): PackItem {
        val pack = checkNotNull(repository.pack(packId)) { "no sticker pack with identifier $packId" }
        return PackItem(pack, repository.isAddedToWhatsApp(packId))
    }
}
