package com.example.myapp.media.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.myapp.media.repository.MediaResourceRepository
import com.example.myapp.media.utils.MediaResourceManager
import com.example.myapp.model.MediaResource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * 媒体资源ViewModel
 * 管理UI状态和处理业务逻辑，连接MediaResourceRepository和UI层
 */
class MediaResourceViewModel(
    private val repository: MediaResourceRepository,
    private val mediaResourceManager: MediaResourceManager
) : ViewModel() {
    // 媒体资源列表状态
    private val _mediaResources = MutableStateFlow<List<MediaResource>>(emptyList())
    val mediaResources: StateFlow<List<MediaResource>> = _mediaResources.asStateFlow()
    
    /**
     * 加载所有媒体资源
     */
    fun loadAllMediaResources() {
        viewModelScope.launch {
            try {
                val scannedResources = withContext(Dispatchers.IO) {
                    mediaResourceManager.getMediaResources()
                }

                val favoriteKeys = withContext(Dispatchers.IO) {
                    repository.getFavoriteMediaResources()
                        .asSequence()
                        .map { "${it.name}|${it.stage}|${it.type.name}" }
                        .toSet()
                }

                _mediaResources.value = scannedResources.map {
                    it.copy(isFavorite = favoriteKeys.contains("${it.name}|${it.stage}|${it.type.name}"))
                }
            } catch (e: Exception) {
                Log.e("MediaResourceViewModel", "Failed to load all media resources: ${e.message}", e)
            }
        }
    }

    fun toggleFavorite(resource: MediaResource) {
        viewModelScope.launch {
            try {
                val updated = resource.copy(isFavorite = !resource.isFavorite)
                withContext(Dispatchers.IO) {
                    repository.setFavoriteStatus(updated, updated.isFavorite)
                }

                val currentList = _mediaResources.value.toMutableList()
                val index = currentList.indexOfFirst { it.uri == resource.uri && it.type == resource.type && it.stage == resource.stage }
                if (index != -1) {
                    currentList[index] = updated
                    _mediaResources.value = currentList
                }
            } catch (e: Exception) {
                Log.e("MediaResourceViewModel", "Failed to toggle favorite: ${e.message}", e)
            }
        }
    }
    
    /**
     * 根据标题和阶段获取实际的媒体资源
     * @param title 资源标题
     * @param stage 资源阶段
     * @return 匹配的媒体资源，或null
     */
    fun getMediaResource(title: String, stage: String): MediaResource? {
        return try {
            mediaResourceManager.getMediaResourceByTitleAndStage(title, stage)
        } catch (e: Exception) {
            Log.e("MediaResourceViewModel", "Failed to get media resource for title '$title' and stage '$stage': ${e.message}", e)
            null
        }
    }
    
    /**
     * 根据ID获取媒体资源
     * @param id 资源ID
     * @return 媒体资源，或null
     */
    fun getMediaResourceById(id: Long, onResult: (MediaResource?) -> Unit) {
        viewModelScope.launch {
            try {
                val resource = repository.getMediaResourceById(id)
                onResult(resource)
            } catch (e: Exception) {
                Log.e("MediaResourceViewModel", "Failed to get media resource by id $id: ${e.message}")
                onResult(null)
            }
        }
    }
}
