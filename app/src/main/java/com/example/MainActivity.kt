package com.example

import android.graphics.Color
import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.local.MediaFileStorage
import com.example.data.local.MixerPreferences
import com.example.data.local.MvPlayerDatabase
import com.example.data.local.MvPlayerRepository
import com.example.data.remote.CloudCatalogRepository
import com.example.navigation.MvNavApp
import com.example.ui.theme.MvPlayerTheme
import com.example.viewmodel.MainViewModel
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
        )
        setContent {
            MvPlayerTheme {
                val viewModel: MainViewModel = viewModel(
                    factory = viewModelFactory {
                        initializer {
                            val app = checkNotNull(this[APPLICATION_KEY]) {
                                "APPLICATION_KEY missing from CreationExtras"
                            }
                            val firebaseReady = runCatching {
                                FirebaseApp.getApps(app).isNotEmpty() ||
                                    FirebaseApp.initializeApp(app) != null
                            }.getOrElse { e ->
                                Log.w(TAG, "Firebase not initialized in this APK: ${e.message}")
                                false
                            }

                            val databaseId = runCatching {
                                app.getString(R.string.firestore_database_id)
                            }.getOrNull()

                            val firestore = if (firebaseReady && !databaseId.isNullOrBlank()) {
                                runCatching { FirebaseFirestore.getInstance(databaseId) }
                                    .onFailure { Log.w(TAG, "Firestore init failed: ${it.message}") }
                                    .getOrNull()
                            } else {
                                null
                            }

                            val auth = if (firebaseReady) {
                                runCatching { Firebase.auth }
                                    .onFailure { Log.w(TAG, "FirebaseAuth init failed: ${it.message}") }
                                    .getOrNull()
                            } else {
                                null
                            }

                            val roomDb = MvPlayerDatabase.getInstance(app)
                            val localRepo = MvPlayerRepository(
                                dao = roomDb.mvPlayerDao(),
                                storage = MediaFileStorage(app),
                                mixerPreferences = MixerPreferences(app)
                            )
                            val cloudRepo = if (firestore != null && auth != null) {
                                CloudCatalogRepository(db = firestore, auth = auth)
                            } else {
                                null
                            }
                            MainViewModel(
                                appContext = app,
                                auth = auth,
                                cloudRepository = cloudRepo,
                                localRepository = localRepo
                            )
                        }
                    }
                )
                MvNavApp(viewModel = viewModel)
            }
        }
    }

    companion object {
        private const val TAG = "MainActivity"
    }
}
