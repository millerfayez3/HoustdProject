package com.houstd.app

import android.app.Activity
import android.app.Application
import android.content.Intent
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import com.google.android.material.floatingactionbutton.FloatingActionButton
import com.houstd.app.R
import com.houstd.app.data.repository.HoustdRepository
import com.houstd.app.ui.chat.ChatHostActivity
import com.houstd.app.util.PrefsManager
import androidx.appcompat.app.AppCompatDelegate
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class HoustdApp : Application() {

    companion object {
        lateinit var app: HoustdApp
            private set
    }

    override fun onCreate() {
        app = this
        super.onCreate()
        applyTheme()
        scheduleNotificationWorker()
        registerActivityLifecycleCallbacks(object : ActivityLifecycleCallbacks {
            override fun onActivityCreated(activity: Activity, savedInstanceState: Bundle?) {}
            override fun onActivityStarted(activity: Activity) {}
            override fun onActivityResumed(activity: Activity) {
                // List of allowed home screens
                val allowedActivities = listOf(
                    "StudentHomeActivity",
                    "OwnerHomeActivity",
                    "AdminDashboardActivity"
                )
                
                if (allowedActivities.none { activity.javaClass.simpleName == it }) {
                    // Hide FAB if it exists on unallowed activity (though it shouldn't be injected)
                    activity.findViewById<View>(android.R.id.content)?.findViewWithTag<View>("GLOBAL_CHAT_FAB")?.visibility = View.GONE
                    return
                }

                injectChatFab(activity)
            }
            override fun onActivityPaused(activity: Activity) {}
            override fun onActivityStopped(activity: Activity) {}
            override fun onActivitySaveInstanceState(activity: Activity, outState: Bundle) {}
            override fun onActivityDestroyed(activity: Activity) {}
        })
    }

    private fun injectChatFab(activity: Activity) {
        val root = activity.findViewById<ViewGroup>(android.R.id.content) ?: return
        
        // Avoid duplicate FAB
        if (root.findViewWithTag<View>("GLOBAL_CHAT_FAB") != null) {
            root.findViewWithTag<View>("GLOBAL_CHAT_FAB").visibility = View.VISIBLE
            return
        }

        val fab = FloatingActionButton(activity).apply {
            tag = "GLOBAL_CHAT_FAB"
            setImageResource(R.drawable.ic_chat)
            contentDescription = "Chat Support"
            backgroundTintList = activity.getColorStateList(R.color.navy_primary)
            imageTintList = activity.getColorStateList(R.color.white)
            
            val params = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.WRAP_CONTENT,
                FrameLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                gravity = Gravity.BOTTOM or Gravity.END
                setMargins(0, 0, 60, 200) // Positioned above bottom nav usually
            }
            layoutParams = params
            
            setOnClickListener {
                if (!PrefsManager.isLoggedIn(activity)) return@setOnClickListener
                visibility = View.GONE
                CoroutineScope(Dispatchers.Main).launch {
                    val result = HoustdRepository.startBotChat()
                    result.onSuccess { threadId ->
                        activity.startActivity(Intent(activity, ChatHostActivity::class.java).apply {
                            putExtra("CHAT_MODE", "bot")
                            putExtra("THREAD_ID", threadId)
                            putExtra("CHAT_TITLE", "Houstd Assistant")
                            putExtra("CHAT_SUBTITLE", "Online · Typically replies instantly")
                        })
                    }
                    visibility = View.VISIBLE
                }
            }
        }
        
        root.addView(fab)
    }

    private fun applyTheme() {
        val mode = PrefsManager.getThemeMode(this)
        val appCompatMode = when (mode) {
            1 -> AppCompatDelegate.MODE_NIGHT_NO
            2 -> AppCompatDelegate.MODE_NIGHT_YES
            else -> AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM
        }
        AppCompatDelegate.setDefaultNightMode(appCompatMode)
    }

    private fun scheduleNotificationWorker() {
        val request = androidx.work.PeriodicWorkRequestBuilder<com.houstd.app.data.worker.NotificationWorker>(
            15, java.util.concurrent.TimeUnit.MINUTES
        ).build()
        androidx.work.WorkManager.getInstance(this).enqueueUniquePeriodicWork(
            "HoustdNotificationWorker",
            androidx.work.ExistingPeriodicWorkPolicy.KEEP,
            request
        )
    }
}
