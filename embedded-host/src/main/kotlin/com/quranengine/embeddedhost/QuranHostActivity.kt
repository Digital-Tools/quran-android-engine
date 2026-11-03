package com.quranengine.embeddedhost

import android.app.Activity
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.lifecycle.lifecycleScope
import com.quranengine.app.MainViewModel
import com.quranengine.core.localization.AppLanguage
import com.quranengine.data.annotation.persistence.LastPagePersistence
import com.quranengine.domain.readingservice.ReadingResourcesService
import com.quranengine.domain.translationservice.QuranContentBootstrap
import com.quranengine.features.appstructure.DeepLinkHandler
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

@AndroidEntryPoint
class QuranHostActivity : ComponentActivity() {
    private val viewModel: MainViewModel by viewModels()

    @Inject lateinit var deepLinkHandler: DeepLinkHandler
    @Inject lateinit var lastPagePersistence: LastPagePersistence
    @Inject lateinit var quranContentBootstrap: QuranContentBootstrap
    @Inject lateinit var readingResourcesService: ReadingResourcesService

    override fun onCreate(savedInstanceState: Bundle?) {
        // The reader's words follow the host app's language (before any UI).
        AppLanguage.code = QuranHostContract.language(intent) ?: "en"
        super.onCreate(savedInstanceState)
        quranContentBootstrap.start()
        // Usually already started by the host app at launch; started once.
        QuranContentPrefetch.start(this)
        // Transparent scrims so mushaf chrome can paint into status / nav bars.
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.auto(
                lightScrim = Color.TRANSPARENT,
                darkScrim = Color.TRANSPARENT,
            ),
            navigationBarStyle = SystemBarStyle.auto(
                lightScrim = Color.TRANSPARENT,
                darkScrim = Color.TRANSPARENT,
            ),
        )
        observeLastPage()

        val initialDeepLinkUri = QuranHostContract.initialPage(intent)?.let { page ->
            "quranengine://page/$page"
        } ?: intent?.dataString

        setContent {
            QuranHostScreen(
                viewModel = viewModel,
                deepLinkHandler = deepLinkHandler,
                initialDeepLinkUri = initialDeepLinkUri,
                forcedAppearanceMode = QuranHostContract.forcedAppearanceMode(intent),
                showCloseButton = QuranHostContract.showCloseButton(intent),
                onClose = ::finish,
                onOpenPrayerSheet = {
                    QuranHostContract.onPrayerSheetRequested?.invoke()
                },
            )
        }
    }

    private fun observeLastPage() {
        setActivityResult(lastPage = null)
        lifecycleScope.launch {
            lastPagePersistence.lastPages().collectLatest { pages ->
                val lastPage = pages.maxByOrNull { it.modifiedOn }?.page
                setActivityResult(lastPage)
            }
        }
    }

    private fun setActivityResult(lastPage: Int?) {
        setResult(Activity.RESULT_OK, QuranHostContract.resultIntent(lastPage))
    }
}
