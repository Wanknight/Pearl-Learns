package com.example.myapp.core

import android.content.Context
import android.os.Bundle
import androidx.lifecycle.AbstractSavedStateViewModelFactory
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.savedstate.SavedStateRegistryOwner
import com.example.myapp.activity.ActivityAssetRepository
import com.example.myapp.activity.ActivitySessionStore
import com.example.myapp.content.ContentPackManager
import com.example.myapp.content.MediaAssetResolver
import com.example.myapp.feedback.FeedbackManager
import com.example.myapp.ota.OtaUpdateManager
import com.example.myapp.coursepackage.CoursePackageImporter
import com.example.myapp.curriculum.ImportedDatabaseCourseProvider
import com.example.myapp.curriculum.TprSubjectCourseProvider
import com.example.myapp.curriculum.UnifiedCourseSessionResolver
import com.example.myapp.database.AppDatabase
import com.example.myapp.media.repository.MediaResourceRepository
import com.example.myapp.media.service.MediaPlayerService
import com.example.myapp.media.utils.MediaResourceManager
import com.example.myapp.media.viewmodel.MediaPlayerViewModel
import com.example.myapp.media.viewmodel.MediaResourceViewModel
import com.example.myapp.profile.ChildProfileStore
import com.example.myapp.runtime.CourseSessionViewModel
import com.example.myapp.tpr.repository.TprRepository
import com.example.myapp.tpr.viewmodel.HomeViewModel
import com.example.myapp.tpr.viewmodel.TprViewModel
import com.example.myapp.utils.UserPreferences

class AppContainer(context: Context) {
    private val appContext: Context = context.applicationContext

    val database: AppDatabase by lazy { AppDatabase.getInstance(appContext) }
    val userPreferences: UserPreferences by lazy { UserPreferences.getInstance(appContext) }
    val childProfileStore: ChildProfileStore by lazy { ChildProfileStore(userPreferences) }
    val activitySessionStore: ActivitySessionStore by lazy { ActivitySessionStore(appContext) }
    val activityAssetRepository: ActivityAssetRepository by lazy { ActivityAssetRepository(appContext) }
    val mediaAssetResolver: MediaAssetResolver by lazy { MediaAssetResolver.getInstance(appContext) }
    val contentPackManager: ContentPackManager by lazy { ContentPackManager(appContext, mediaAssetResolver) }
    val otaUpdateManager: OtaUpdateManager by lazy { OtaUpdateManager(appContext) }
    val feedbackManager: FeedbackManager by lazy { FeedbackManager(appContext) }

    val tprRepository: TprRepository by lazy { TprRepository(database) }
    val mediaResourceRepository: MediaResourceRepository by lazy { MediaResourceRepository(database) }
    val mediaResourceManager: MediaResourceManager by lazy { MediaResourceManager(appContext) }
    val mediaPlayerService: MediaPlayerService by lazy { MediaPlayerService.getInstance(appContext) }

    val courseSessionResolver: UnifiedCourseSessionResolver by lazy {
        UnifiedCourseSessionResolver(
            tprProvider = TprSubjectCourseProvider(appContext),
            importedProvider = ImportedDatabaseCourseProvider(database)
        )
    }

    val coursePackageImporter: CoursePackageImporter by lazy {
        CoursePackageImporter(appContext, database)
    }

    val homeViewModelFactory: ViewModelProvider.Factory = singleFactory {
        HomeViewModel(tprRepository)
    }

    val tprViewModelFactory: ViewModelProvider.Factory = singleFactory {
        TprViewModel(tprRepository, mediaResourceManager)
    }

    val mediaResourceViewModelFactory: ViewModelProvider.Factory = singleFactory {
        MediaResourceViewModel(mediaResourceRepository, mediaResourceManager)
    }

    val mediaPlayerViewModelFactory: ViewModelProvider.Factory = singleFactory {
        MediaPlayerViewModel(mediaPlayerService)
    }

    fun courseSessionViewModelFactory(
        owner: SavedStateRegistryOwner,
        defaultArgs: Bundle? = null
    ): ViewModelProvider.Factory {
        return object : AbstractSavedStateViewModelFactory(owner, defaultArgs) {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(
                key: String,
                modelClass: Class<T>,
                handle: SavedStateHandle
            ): T {
                if (modelClass.isAssignableFrom(CourseSessionViewModel::class.java)) {
                    return CourseSessionViewModel(handle, courseSessionResolver) as T
                }
                throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
            }
        }
    }

    private inline fun <reified VM : ViewModel> singleFactory(
        crossinline creator: () -> VM
    ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (modelClass.isAssignableFrom(VM::class.java)) {
                return creator() as T
            }
            throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
        }
    }
}
