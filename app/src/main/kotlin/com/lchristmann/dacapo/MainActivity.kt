package com.lchristmann.dacapo

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.lchristmann.dacapo.domain.SharedLink
import com.lchristmann.dacapo.ui.BackupViewModel
import com.lchristmann.dacapo.ui.DacapoNavigation
import com.lchristmann.dacapo.ui.HomeKey
import com.lchristmann.dacapo.ui.LibraryViewModel
import com.lchristmann.dacapo.ui.ShareKey

class MainActivity : ComponentActivity() {
    private val factory = viewModelFactory {
        val container by lazy { (application as DacapoApp).container }
        initializer { LibraryViewModel(container.repository, container.clock, container.scope) }
        initializer { BackupViewModel(container.repository) }
    }
    private val library: LibraryViewModel by viewModels { factory }
    private val backup: BackupViewModel by viewModels { factory }

    override fun onCreate(savedInstanceState: Bundle?) {
        val splash = installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        splash.setKeepOnScreenCondition { library.library.value == null }
        val shared = intent.takeIf { it.action == Intent.ACTION_SEND }?.let {
            SharedLink.parse(it.getStringExtra(Intent.EXTRA_TEXT), it.getStringExtra(Intent.EXTRA_SUBJECT))
        }
        val start = shared?.let { ShareKey(it.url, it.title) } ?: HomeKey
        setContent { DacapoNavigation(library, backup, start, onLeave = ::finish) }
    }
}
