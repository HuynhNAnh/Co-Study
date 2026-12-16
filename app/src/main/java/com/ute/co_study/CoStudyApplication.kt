package com.ute.co_study

import android.app.Activity
import android.app.Application
import android.os.Bundle
import com.ute.co_study.data.CoStudyDatabase
import com.ute.co_study.data.remote.SupabaseClientFactory
import com.ute.co_study.data.remote.SupabaseConfig
import com.ute.co_study.data.remote.SupabaseRemoteDataSource
import com.ute.co_study.data.remote.SupabaseSyncManager
import com.ute.co_study.repository.CoStudyRepository

/**
 * Container Singleton toàn ứng dụng cho Room Database, tầng Supabase (Retrofit + Realtime)
 * và CoStudyRepository dùng chung cho cả 5 Activity.
 */
class CoStudyApplication : Application() {

    val database: CoStudyDatabase by lazy {
        CoStudyDatabase.getDatabase(this)
    }

    val supabaseConfig: SupabaseConfig by lazy {
        SupabaseConfig.fromBuildConfig()
    }

    private val okHttpClient by lazy {
        SupabaseClientFactory.createOkHttpClient(supabaseConfig)
    }

    val remoteDataSource: SupabaseRemoteDataSource? by lazy {
        if (supabaseConfig.isConfigured) {
            val api = SupabaseClientFactory.createApiService(supabaseConfig, okHttpClient)
            SupabaseRemoteDataSource(supabaseConfig, api)
        } else {
            null
        }
    }

    val syncManager: SupabaseSyncManager? by lazy {
        remoteDataSource?.let { remote ->
            SupabaseSyncManager(
                context = this,
                database = database,
                remote = remote,
                okHttpClient = okHttpClient
            )
        }
    }

    val repository: CoStudyRepository by lazy {
        CoStudyRepository(
            dao = database.coStudyDao(),
            database = database,
            remote = remoteDataSource,
            syncManager = syncManager
        )
    }

    private var startedActivityCount: Int = 0

    override fun onCreate() {
        super.onCreate()
        registerActivityLifecycleCallbacks(object : ActivityLifecycleCallbacks {
            override fun onActivityStarted(activity: Activity) {
                val wasBackground = startedActivityCount == 0
                startedActivityCount++
                if (wasBackground) {
                    syncManager?.startLiveSync()
                }
            }

            override fun onActivityStopped(activity: Activity) {
                startedActivityCount = (startedActivityCount - 1).coerceAtLeast(0)
                if (startedActivityCount == 0 && !activity.isChangingConfigurations) {
                    syncManager?.stopLiveSync()
                }
            }

            override fun onActivityCreated(activity: Activity, savedInstanceState: Bundle?) = Unit
            override fun onActivityResumed(activity: Activity) = Unit
            override fun onActivityPaused(activity: Activity) = Unit
            override fun onActivitySaveInstanceState(activity: Activity, outState: Bundle) = Unit
            override fun onActivityDestroyed(activity: Activity) = Unit
        })
    }
}
