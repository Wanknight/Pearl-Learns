package com.example.myapp.notifications

import android.content.ComponentName
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertNotNull
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class DailyCourseReminderManifestTest {
    @Test
    fun receiversAreDeclared() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val pm = context.packageManager

        assertNotNull(pm.getReceiverInfo(ComponentName(context, DailyCourseReminderReceiver::class.java), 0))
        assertNotNull(pm.getReceiverInfo(ComponentName(context, DailyCourseBootReceiver::class.java), 0))
    }
}

