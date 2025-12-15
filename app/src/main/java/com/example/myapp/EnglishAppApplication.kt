package com.example.myapp

import android.app.Application
import android.util.Log
import dagger.hilt.android.HiltAndroidApp
import com.example.myapp.media.utils.AssetResourceExtractor
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * 应用程序类，启用Hilt依赖注入
 */
@HiltAndroidApp
class EnglishAppApplication : Application() {
    private val TAG = "EnglishAppApplication"
    private lateinit var assetResourceExtractor: AssetResourceExtractor
    
    override fun onCreate() {
        super.onCreate()
        
        // 初始化资源提取器
        assetResourceExtractor = AssetResourceExtractor(this)
        
        // 在后台线程提取资源
        extractResourcesInBackground()
    }
    
    /**
     * 在后台线程提取资源
     */
    private fun extractResourcesInBackground() {
        CoroutineScope(Dispatchers.IO).launch {
            Log.i(TAG, "开始提取资源...")
            
            val isExtracted = assetResourceExtractor.isResourcesExtracted()
            if (!isExtracted) {
                val success = assetResourceExtractor.extractAllResources()
                if (success) {
                    Log.i(TAG, "资源提取成功")
                } else {
                    Log.e(TAG, "资源提取失败")
                }
            } else {
                Log.i(TAG, "资源已提取，跳过")
            }
        }
    }
}
