package com.example

import android.graphics.Color
import android.os.Bundle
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
                            val databaseId = app.getString(R.string.firestore_database_id)
                            val firestore = FirebaseFirestore.getInstance(databaseId)
                            val auth = Firebase.auth
                            val roomDb = MvPlayerDatabase.getInstance(app)
                            val localRepo = MvPlayerRepository(
                                dao = roomDb.mvPlayerDao(),
                                storage = MediaFileStorage(app),
                                mixerPreferences = MixerPreferences(app)
                            )
                            val cloudRepo = CloudCatalogRepository(
                                db = firestore,
                                auth = auth
                            )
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
}
