package com.homeverse.ai

import android.app.Application
import com.homeverse.ai.data.AppDatabase
import com.homeverse.ai.data.Prefs
import com.homeverse.ai.data.Repository
import com.homeverse.ai.notif.DetectionProcessor
import com.homeverse.ai.notif.NotificationHelper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class HomeverseApp : Application() {
    val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    lateinit var repo: Repository; private set
    lateinit var prefs: Prefs; private set
    lateinit var processor: DetectionProcessor; private set

    override fun onCreate() {
        super.onCreate()
        prefs = Prefs(this)
        repo = Repository(AppDatabase.create(this))
        NotificationHelper.createChannel(this)
        processor = DetectionProcessor(this, repo, prefs)
        appScope.launch { repo.ensureDefaults() }
    }
}
