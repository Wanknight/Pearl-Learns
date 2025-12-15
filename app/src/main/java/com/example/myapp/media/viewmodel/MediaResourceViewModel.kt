package com.example.myapp.media.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.myapp.database.MediaResource
import com.example.myapp.media.repository.MediaResourceRepository
import com.example.myapp.media.utils.MediaResourceInfo
import com.example.myapp.media.utils.MediaResourceManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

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
                _mediaResources.value = repository.getAllMediaResources()
            } catch (e: Exception) {
                Log.e("MediaResourceViewModel", "Failed to load all media resources: ${e.message}", e)
            }
        }
    }
    
    /**
     * 根据标题和阶段获取实际的媒体资源文件路径
     * @param title 资源标题
     * @param stage 资源阶段
     * @return 匹配的媒体资源信息，或null
     */
    fun getMediaResourceInfo(title: String, stage: String): MediaResourceInfo? {
        return try {
            mediaResourceManager.getMediaResourceByTitleAndStage(title, stage)
        } catch (e: Exception) {
            Log.e("MediaResourceViewModel", "Failed to get media resource info for title '$title' and stage '$stage': ${e.message}", e)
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
                Log.e("MediaResourceViewModel", "Failed to get media resource by id $id: ${e.message}", e)
                onResult(null)
            }
        }
    }
}
