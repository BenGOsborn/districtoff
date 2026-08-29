package com.bengosborn.distractoff

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.room.Room
import com.bengosborn.distractoff.lib.AndroidAppsProvider
import com.bengosborn.distractoff.lib.SystemClock
import com.bengosborn.distractoff.lib.blockgroupsstore.DistractOffDatabase
import com.bengosborn.distractoff.lib.blockgroupsstore.RoomBlockGroupsStore
import com.bengosborn.distractoff.lib.blocking.BlockingForegroundService
import com.bengosborn.distractoff.screens.HomeScreen
import com.bengosborn.distractoff.ui.theme.DistractOffTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val clock = SystemClock()
        val appsProvider = AndroidAppsProvider(applicationContext, clock)
        val database = Room.databaseBuilder(
            applicationContext,
            DistractOffDatabase::class.java,
            "distractoff.db"
        ).build()
        val blockGroupsStore = RoomBlockGroupsStore(database)

        BlockingForegroundService.start(applicationContext)

        enableEdgeToEdge()
        setContent {
            DistractOffTheme {
                HomeScreen(
                    appsProvider = appsProvider,
                    blockGroupsStore = blockGroupsStore
                )
            }
        }
    }
}
