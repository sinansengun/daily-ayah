package com.cufica.dailyayah

import android.Manifest
import android.os.Bundle
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.FormatListNumbered
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Surface
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.lifecycle.Lifecycle
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavController
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.cufica.dailyayah.ui.daily.AyahRoute
import com.cufica.dailyayah.ui.daily.DailyAyahRoute
import com.cufica.dailyayah.ui.daily.DetailDestination
import com.cufica.dailyayah.ui.daily.DetailScreen
import com.cufica.dailyayah.ui.quran.SurahListRoute
import com.cufica.dailyayah.ui.quran.SurahReaderRoute
import com.cufica.dailyayah.ui.quran.SurahReaderViewModel
import com.cufica.dailyayah.ui.theme.DailyAyahTheme
import com.cufica.dailyayah.ui.zikirmatik.ZikirmatikRoute
import com.cufica.dailyayah.ui.prayer.PrayerTimesRoute
import com.cufica.dailyayah.ui.settings.NotificationSettingsScreen
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    private var notificationPermissionGranted by mutableStateOf(false)
    private val notificationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted -> notificationPermissionGranted = granted }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        notificationPermissionGranted = notificationPermissionGranted()
        requestNotificationPermission()
        val opensZikirmatik = intent?.data?.host == "zikirmatik"
        setContent {
            DailyAyahTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    DailyAyahApp(
                        opensZikirmatik,
                        notificationPermissionGranted,
                        ::requestNotificationPermission
                    )
                }
            }
        }
    }

    private fun requestNotificationPermission() {
        if (
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    private fun notificationPermissionGranted(): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
}

private enum class Tab(val route: String, val label: String, val icon: ImageVector) {
    Daily("daily", "Günün Ayeti", Icons.Outlined.AutoStories),
    Surahs("surahs", "Sureler", Icons.AutoMirrored.Outlined.MenuBook),
    Zikirmatik("zikirmatik", "Zikir", Icons.Outlined.FormatListNumbered),
    PrayerTimes("prayer-times", "Vakitler", Icons.Outlined.Schedule)
}

@Composable
private fun DailyAyahApp(
    opensZikirmatik: Boolean,
    notificationPermissionGranted: Boolean,
    onRequestNotificationPermission: () -> Unit
) {
    val navController = rememberNavController()
    val currentEntry by navController.currentBackStackEntryAsState()
    val currentRoute = currentEntry?.destination?.route

    var initialTabHandled by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        if (opensZikirmatik && !initialTabHandled) navController.navigateToTab(Tab.Zikirmatik)
        initialTabHandled = true
    }

    Scaffold(
        bottomBar = {
            if (Tab.entries.any { it.route == currentRoute }) NavigationBar {
                Tab.entries.forEach { tab ->
                    NavigationBarItem(
                        selected = currentRoute == tab.route,
                        onClick = { navController.navigateToTab(tab) },
                        icon = { Icon(tab.icon, contentDescription = null) },
                        label = { Text(tab.label, maxLines = 1) },
                        colors = NavigationBarItemDefaults.colors(indicatorColor = MaterialTheme.colorScheme.primaryContainer)
                    )
                }
            }
        }
    ) { contentPadding ->
        NavHost(
            navController = navController,
            startDestination = Tab.Daily.route,
            modifier = Modifier.fillMaxSize().padding(contentPadding)
        ) {
            composable(Tab.Daily.route) {
                DailyAyahRoute(
                    onOpenDetail = { navController.navigate(it.toRoute()) },
                    onOpenSettings = { navController.navigate("settings") }
                )
            }
            composable(Tab.Surahs.route) {
                SurahListRoute(onOpenSurah = { surah, ayah -> navController.navigate("surahs/$surah/$ayah") })
            }
            composable(Tab.Zikirmatik.route) { ZikirmatikRoute() }
            composable(Tab.PrayerTimes.route) { PrayerTimesRoute() }
            composable("settings") {
                NotificationSettingsScreen(
                    notificationPermissionGranted = notificationPermissionGranted,
                    onRequestNotificationPermission = onRequestNotificationPermission
                )
            }
            composable("surahs/$AYAH_ARGS", ayahArguments) { entry ->
                SurahReaderRoute(
                    onBack = { navController.popFrom(entry) },
                    onOpenTafsir = { surah, ayah ->
                        navController.navigate(DetailDestination.Tafsir(AyahRoute(surah, ayah)).toRoute())
                    }
                )
            }
            composable("tafsir/$AYAH_ARGS", ayahArguments) { entry ->
                DetailScreen(
                    DetailDestination.Tafsir(entry.ayahRoute()),
                    onBack = { navController.popFrom(entry) },
                    onReadSurah = { navController.navigate("surahs/$it/1") }
                )
            }
            composable("surah-info/$AYAH_ARGS", ayahArguments) { entry ->
                DetailScreen(
                    DetailDestination.Surah(entry.ayahRoute()),
                    onBack = { navController.popFrom(entry) },
                    onReadSurah = { navController.navigate("surahs/$it/1") }
                )
            }
        }
    }
}

private const val AYAH_ARGS = "{${SurahReaderViewModel.SURAH_ARG}}/{${SurahReaderViewModel.AYAH_ARG}}"

private val ayahArguments = listOf(
    navArgument(SurahReaderViewModel.SURAH_ARG) { type = NavType.IntType },
    navArgument(SurahReaderViewModel.AYAH_ARG) { type = NavType.IntType }
)

private fun NavBackStackEntry.ayahRoute() = AyahRoute(
    surahNumber = requireNotNull(arguments).getInt(SurahReaderViewModel.SURAH_ARG),
    ayahNumber = requireNotNull(arguments).getInt(SurahReaderViewModel.AYAH_ARG)
)

private fun DetailDestination.toRoute(): String = when (this) {
    is DetailDestination.Tafsir -> "tafsir/${route.surahNumber}/${route.ayahNumber}"
    is DetailDestination.Surah -> "surah-info/${route.surahNumber}/${route.ayahNumber}"
}

private fun NavController.navigateToTab(tab: Tab) = navigate(tab.route) {
    popUpTo(graph.findStartDestination().id) { saveState = true }
    launchSingleTop = true
    restoreState = true
}

// A second tap during the exit transition must not pop the screen underneath.
private fun NavController.popFrom(entry: NavBackStackEntry) {
    if (entry.lifecycle.currentState == Lifecycle.State.RESUMED) popBackStack()
}
