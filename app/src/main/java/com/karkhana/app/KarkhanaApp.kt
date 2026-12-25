package com.karkhana.app

import android.app.Application
import android.content.ComponentCallbacks2
import com.karkhana.app.data.db.KarkhanaDatabase
import com.karkhana.app.data.prefs.AppPrefs
import com.karkhana.app.data.repository.KarkhanaRepository
import com.karkhana.app.util.PhotoStore

class KarkhanaApp : Application() {
    lateinit var prefs: AppPrefs
        private set

    val database: KarkhanaDatabase
        get() = KarkhanaDatabase.get(this)

    @Volatile
    private var cachedDb: KarkhanaDatabase? = null

    @Volatile
    private var cachedRepo: KarkhanaRepository? = null

    val repository: KarkhanaRepository
        get() {
            val existing = cachedRepo
            val currentDb = cachedDb
            if (existing != null && currentDb != null && currentDb === database) return existing
            return synchronized(KarkhanaDatabase.dbLock) {
                val dbNow = database
                val repoNow = cachedRepo
                if (repoNow != null && cachedDb === dbNow) {
                    repoNow
                } else {
                    KarkhanaRepository(this, dbNow).also {
                        cachedDb = dbNow
                        cachedRepo = it
                    }
                }
            }
        }

    fun resetRepositoryCache() {
        synchronized(KarkhanaDatabase.dbLock) {
            cachedRepo = null
            cachedDb = null
        }
    }

    override fun onCreate() {
        super.onCreate()
        prefs = AppPrefs(this)
    }

    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        if (level >= ComponentCallbacks2.TRIM_MEMORY_BACKGROUND) {
            PhotoStore.clearCache()
        }
    }
}
