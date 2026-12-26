package com.lchristmann.dacapo

import android.app.Application
import android.content.Context
import androidx.room.Room
import com.lchristmann.dacapo.data.DacapoDatabase
import com.lchristmann.dacapo.data.LibraryRepository
import java.time.Clock
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

/** The object graph. It is small enough to be written down instead of generated, see docs/decisions.md. */
class AppContainer(context: Context) {
    val clock: Clock = Clock.systemDefaultZone()
    val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    val repository: LibraryRepository by lazy {
        LibraryRepository(Room.databaseBuilder(context, DacapoDatabase::class.java, "dacapo.db").build(), clock)
    }
}

class DacapoApp : Application() {
    val container by lazy { AppContainer(this) }
}
