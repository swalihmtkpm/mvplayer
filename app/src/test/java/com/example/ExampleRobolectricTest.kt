package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.MediaFileStorage
import com.example.data.local.MixerPreferences
import com.example.data.local.MvPlayerDatabase
import com.example.data.local.MvPlayerRepository
import com.example.viewmodel.MainViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @Test
    fun `read string from context`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("MV PLAYER", appName)
    }

    @Test
    fun `MainViewModel initializes safely without Firebase config`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = MvPlayerDatabase.getInstance(context)
        val localRepo = MvPlayerRepository(
            dao = db.mvPlayerDao(),
            storage = MediaFileStorage(context),
            mixerPreferences = MixerPreferences(context)
        )
        val vm = MainViewModel(
            appContext = context,
            auth = null,
            cloudRepository = null,
            localRepository = localRepo
        )
        assertFalse(vm.isCloudConfigured)
        assertNotNull(vm.catalogError.value)
        assertTrue(vm.allTracks.value.isEmpty())
    }
}
