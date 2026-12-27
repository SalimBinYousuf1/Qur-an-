package com.example

import android.content.Context
import android.content.ContextWrapper
import android.content.res.Configuration
import android.content.res.Resources
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.LocalActivityResultRegistryOwner
import androidx.activity.compose.LocalOnBackPressedDispatcherOwner
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.MoreHoriz
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.data.prefs.ReadingMode
import com.example.data.prefs.UserSettings
import com.example.feature.about.AboutScreen
import com.example.feature.audio.AudioHomeScreen
import com.example.feature.audio.AudioPlayerScreen
import com.example.feature.audio.DownloadsScreen
import com.example.feature.audio.ReciterScreen
import com.example.feature.bookmarks.BookmarksScreen
import com.example.feature.hadith.HadithScreen
import com.example.feature.home.HomeScreen
import com.example.feature.hub.DailyDuasScreen
import com.example.feature.hub.DuroodsScreen
import com.example.feature.hub.HijriCalendarScreen
import com.example.feature.hub.NamesOfAllahScreen
import com.example.feature.hub.QadaTrackerScreen
import com.example.feature.hub.RingtonesScreen
import com.example.feature.hub.SehriIftarScreen
import com.example.feature.hub.TasbihScreen
import com.example.feature.hub.WallpapersScreen
import com.example.feature.hub.ZakatCalculatorScreen
import com.example.feature.more.MoreScreen
import com.example.feature.notes.NotesScreen
import com.example.feature.qibla.QiblaScreen
import com.example.feature.quran.QuranTabScreen
import com.example.feature.reader.ReaderScreen
import com.example.feature.search.SearchScreen
import com.example.feature.settings.CalculationMethodScreen
import com.example.feature.settings.SettingsScreen
import com.example.feature.settings.TranslationScreen
import com.example.feature.splash.SplashScreen
import com.example.feature.welcome.WelcomeScreen
import androidx.compose.material3.HorizontalDivider
import com.example.ui.components.BottomTabBar
import com.example.ui.components.DayNightAmbienceEffect
import com.example.ui.components.DayNightTransitionBackdrop
import com.example.ui.components.LocalBottomChromePadding
import com.example.ui.components.MiniPlayerBar
import com.example.ui.components.RainAmbienceEffect
import com.example.ui.components.RainGlassBackdrop
import com.example.ui.components.TabItem
import com.example.ui.components.appBackdropBrush
import com.example.ui.components.rememberDayNightPhase
import com.example.ui.theme.LocalQuranColors
import com.example.ui.theme.QuranAppTheme
import com.example.ui.theme.QuranDimens
import java.util.Locale

private class LocalizedContextWrapper(
    base: Context,
    private val localizedResources: Resources
) : ContextWrapper(base) {
    override fun getResources(): Resources = localizedResources
}

private tailrec fun Context.findComponentActivity(): ComponentActivity? = when (this) {
    is ComponentActivity -> this
    is ContextWrapper -> baseContext.findComponentActivity()
    else -> null
}

object Routes {
    const val SPLASH = "splash"
    const val WELCOME = "welcome"
    const val HOME = "home"
    const val QURAN = "quran"
    const val HADITH = "hadith?bookId={bookId}&num={num}"
    const val QIBLA = "qibla"
    const val MORE = "more"
    const val READER = "reader/{surah}/{ayah}/{page}?highlight={highlight}"
    const val SEARCH = "search?surah={surah}&query={query}"
    const val BOOKMARKS = "bookmarks"
    const val NOTES = "notes"
    const val AUDIO_HOME = "audio_home?promptSurah={promptSurah}"
    const val AUDIO_PLAYER = "audio_player"
    const val DOWNLOADS = "downloads"
    const val RECITER = "reciter"
    const val SETTINGS = "settings"
    const val TRANSLATION = "translation"
    const val CALCULATION_METHOD = "calculation_method"
    const val ABOUT = "about"
    const val SEHRI_IFTAR = "sehri_iftar"
    const val NAMES_OF_ALLAH = "names_of_allah"
    const val DUROODS = "duroods"
    const val DAILY_DUAS = "daily_duas"
    const val TASBIH = "tasbih"
    const val QADA_TRACKER = "qada_tracker"
    const val WALLPAPERS = "wallpapers"
    const val RINGTONES = "ringtones"
    const val HIJRI_CALENDAR = "hijri_calendar"
    const val ZAKAT = "zakat"
    const val WORD_BY_WORD = "word_by_word?surah={surah}"

    fun hadith(bookId: String? = null, num: Int? = null) =
        "hadith?bookId=${android.net.Uri.encode(bookId ?: "")}&num=${num ?: -1}"
    fun reader(surah: Int, ayah: Int, page: Int, highlight: Boolean = false) =
        "reader/$surah/$ayah/$page?highlight=$highlight"
    fun search(surah: Int? = null, query: String? = null) =
        "search?surah=${surah ?: -1}&query=${android.net.Uri.encode(query ?: "")}"
    fun audioHome(promptSurah: Int? = null) = "audio_home?promptSurah=${promptSurah ?: -1}"
    fun wordByWord(surah: Int = 1) = "word_by_word?surah=$surah"
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val appContainer = (application as QuranApp).container
        setContent {
            QuranRootApp(container = appContainer)
        }
    }
}

@Composable
fun QuranRootApp(container: AppContainer) {
    val settings by container.preferences.settings.collectAsStateWithLifecycle(initialValue = UserSettings())
    val audioState by container.audioController.state.collectAsStateWithLifecycle()
    val baseContext = LocalContext.current
    val activity = remember(baseContext) { baseContext.findComponentActivity() }
    val isArabic = settings.language == "ar"

    val localizedConfigContext = remember(settings.language, baseContext) {
        val locale = Locale(settings.language)
        Locale.setDefault(locale)
        val config = Configuration(baseContext.resources.configuration)
        config.setLocale(locale)
        config.setLayoutDirection(locale)
        baseContext.createConfigurationContext(config)
    }
    val wrappedContext = remember(baseContext, localizedConfigContext) {
        LocalizedContextWrapper(baseContext, localizedConfigContext.resources)
    }

    val layoutDir = if (isArabic) LayoutDirection.Rtl else LayoutDirection.Ltr
    val providedValues = remember(wrappedContext, localizedConfigContext, layoutDir, activity) {
        buildList {
            add(LocalContext provides wrappedContext)
            add(LocalConfiguration provides localizedConfigContext.resources.configuration)
            add(LocalLayoutDirection provides layoutDir)
            if (activity != null) {
                add(LocalActivityResultRegistryOwner provides activity)
                add(LocalOnBackPressedDispatcherOwner provides activity)
            }
        }.toTypedArray()
    }

    CompositionLocalProvider(*providedValues) {
        QuranAppTheme(
            themeMode = settings.themeMode,
            uiStyle = settings.uiStyle,
            arabicScript = settings.arabicScript
        ) {
            val navController = rememberNavController()
            val navBackStackEntry by navController.currentBackStackEntryAsState()
            val currentRoute = navBackStackEntry?.destination?.route
            var homeScrolledDown by remember { mutableStateOf(false) }
            var homeScrollToTopSignal by remember { mutableIntStateOf(0) }
            var quranScrolledDown by remember { mutableStateOf(false) }
            var quranScrollToTopSignal by remember { mutableIntStateOf(0) }

            val tabs = remember {
                listOf(
                    TabItem(Routes.HOME, R.string.tab_home, Icons.Outlined.Home, Icons.Filled.Home),
                    TabItem(Routes.QURAN, R.string.tab_quran, Icons.AutoMirrored.Outlined.MenuBook, Icons.AutoMirrored.Filled.MenuBook),
                    TabItem(Routes.HADITH, R.string.tab_hadith, Icons.Outlined.AutoStories, Icons.Filled.AutoStories),
                    TabItem(Routes.QIBLA, R.string.tab_qibla, Icons.Outlined.Explore, Icons.Filled.Explore),
                    TabItem(Routes.MORE, R.string.tab_more, Icons.Outlined.MoreHoriz, Icons.Filled.MoreHoriz)
                )
            }

            val showBottomChrome = currentRoute in setOf(
                Routes.HOME, Routes.QURAN, Routes.HADITH, Routes.QIBLA, Routes.MORE
            )

            val bottomChromePadding = if (showBottomChrome) {
                QuranDimens.BottomTabBarHeight + 22.dp + if (audioState.isActive) 70.dp else 0.dp
            } else {
                0.dp
            }

            val rootColors = LocalQuranColors.current
            val dayNightPhase = rememberDayNightPhase(enabled = rootColors.isDayNight)
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .then(
                        if (rootColors.isAtmospheric) Modifier else Modifier.background(appBackdropBrush())
                    )
            ) {
                if (rootColors.isRainGlass) {
                    RainGlassBackdrop(modifier = Modifier.fillMaxSize())
                }
                if (rootColors.isDayNight) {
                    DayNightTransitionBackdrop(
                        phase = dayNightPhase,
                        modifier = Modifier.fillMaxSize()
                    )
                }
                RainAmbienceEffect(enabled = rootColors.isRainGlass)
                DayNightAmbienceEffect(enabled = rootColors.isDayNight)
                CompositionLocalProvider(LocalBottomChromePadding provides bottomChromePadding) {
                    NavHost(
                        navController = navController,
                        startDestination = Routes.SPLASH,
                        modifier = Modifier.fillMaxSize()
                    ) {
                        composable(Routes.SPLASH) {
                            SplashScreen(
                                container = container,
                                onNavigateToWelcome = {
                                    navController.navigate(Routes.WELCOME) {
                                        popUpTo(Routes.SPLASH) { inclusive = true }
                                    }
                                },
                                onNavigateToHome = {
                                    navController.navigate(Routes.HOME) {
                                        popUpTo(Routes.SPLASH) { inclusive = true }
                                    }
                                }
                            )
                        }

                        composable(Routes.WELCOME) {
                            WelcomeScreen(
                                container = container,
                                onDone = {
                                    navController.navigate(Routes.HOME) {
                                        popUpTo(Routes.WELCOME) { inclusive = true }
                                    }
                                }
                            )
                        }

                        composable(Routes.HOME) {
                            HomeScreen(
                                container = container,
                                onOpenSearch = { navController.navigate(Routes.search()) },
                                onOpenSettings = { navController.navigate(Routes.SETTINGS) },
                                onOpenReader = { surah, ayah, page ->
                                    navController.navigate(Routes.reader(surah, ayah, page, highlight = false))
                                },
                                onOpenAyahOfDay = { surah, ayah, page ->
                                    navController.navigate(Routes.reader(surah, ayah, page, highlight = false))
                                },
                                onOpenQuranTab = {
                                    navController.navigate(Routes.QURAN) {
                                        popUpTo(Routes.HOME) { saveState = true }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                },
                                onOpenAudio = { navController.navigate(Routes.audioHome()) },
                                onOpenBookmarks = { navController.navigate(Routes.BOOKMARKS) },
                                onOpenDownloads = { navController.navigate(Routes.DOWNLOADS) },
                                onOpenHadith = { bookId, num ->
                                    navController.navigate(Routes.hadith(bookId, num)) {
                                        popUpTo(Routes.HOME) { saveState = true }
                                        launchSingleTop = true
                                    }
                                },
                                onOpenMore = {
                                    navController.navigate(Routes.MORE) {
                                        popUpTo(Routes.HOME) { saveState = true }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                },
                                onScrollStateChanged = { homeScrolledDown = it },
                                scrollToTopSignal = homeScrollToTopSignal
                            )
                        }

                        composable(Routes.QURAN) {
                            QuranTabScreen(
                                container = container,
                                onOpenSearch = { navController.navigate(Routes.search()) },
                                onOpenReader = { surah, ayah, page ->
                                    navController.navigate(Routes.reader(surah, ayah, page))
                                },
                                onOpenPage = { page ->
                                    navController.navigate(Routes.reader(-1, 1, page))
                                },
                                onScrollStateChanged = { quranScrolledDown = it },
                                scrollToTopSignal = quranScrollToTopSignal
                            )
                        }

                        composable(
                            route = Routes.HADITH,
                            arguments = listOf(
                                navArgument("bookId") { type = NavType.StringType; defaultValue = "" },
                                navArgument("num") { type = NavType.IntType; defaultValue = -1 }
                            )
                        ) { entry ->
                            val bookId = entry.arguments?.getString("bookId")?.takeIf { it.isNotBlank() }
                            val num = entry.arguments?.getInt("num")?.takeIf { it > 0 }
                            HadithScreen(
                                container = container,
                                initialBookId = bookId,
                                initialHadithNumber = num
                            )
                        }

                        composable(Routes.QIBLA) {
                            QiblaScreen(
                                container = container,
                                onBack = null,
                                onOpenCalculationMethod = { navController.navigate(Routes.CALCULATION_METHOD) },
                                onOpenReader = { surah, ayah, page ->
                                    navController.navigate(Routes.reader(surah, ayah, page, highlight = false))
                                }
                            )
                        }

                        composable(Routes.MORE) {
                            MoreScreen(
                                onOpenAudio = { navController.navigate(Routes.audioHome()) },
                                onOpenWordByWord = { navController.navigate(Routes.wordByWord(1)) },
                                onOpenBookmarks = { navController.navigate(Routes.BOOKMARKS) },
                                onOpenNotes = { navController.navigate(Routes.NOTES) },
                                onOpenSearch = { navController.navigate(Routes.search()) },
                                onOpenSettings = { navController.navigate(Routes.SETTINGS) },
                                onOpenAbout = { navController.navigate(Routes.ABOUT) },
                                onOpenSehriIftar = { navController.navigate(Routes.SEHRI_IFTAR) },
                                onOpenNamesOfAllah = { navController.navigate(Routes.NAMES_OF_ALLAH) },
                                onOpenDuroods = { navController.navigate(Routes.DUROODS) },
                                onOpenDailyDuas = { navController.navigate(Routes.DAILY_DUAS) },
                                onOpenTasbih = { navController.navigate(Routes.TASBIH) },
                                onOpenQadaTracker = { navController.navigate(Routes.QADA_TRACKER) },
                                onOpenWallpapers = { navController.navigate(Routes.WALLPAPERS) },
                                onOpenHijriCalendar = { navController.navigate(Routes.HIJRI_CALENDAR) },
                                onOpenZakat = { navController.navigate(Routes.ZAKAT) }
                            )
                        }

                        composable(
                            route = Routes.READER,
                            arguments = listOf(
                                navArgument("surah") { type = NavType.IntType },
                                navArgument("ayah") { type = NavType.IntType },
                                navArgument("page") { type = NavType.IntType },
                                navArgument("highlight") { type = NavType.BoolType; defaultValue = false }
                            )
                        ) { entry ->
                            val surah = entry.arguments?.getInt("surah") ?: 1
                            val ayah = entry.arguments?.getInt("ayah") ?: 1
                            val page = entry.arguments?.getInt("page") ?: 1
                            val highlight = entry.arguments?.getBoolean("highlight") ?: false
                            ReaderScreen(
                                container = container,
                                surahId = surah,
                                ayahNumber = ayah,
                                page = page,
                                modeOverride = null,
                                highlightLanding = highlight,
                                onBack = { navController.popBackStack() },
                                onOpenSearchForSurah = { sId -> navController.navigate(Routes.search(surah = sId)) },
                                onOpenAudio = { promptSurah -> navController.navigate(Routes.audioHome(promptSurah)) },
                                onOpenTranslation = { navController.navigate(Routes.TRANSLATION) },
                                onOpenSettings = { navController.navigate(Routes.SETTINGS) }
                            )
                        }

                        composable(
                            route = Routes.SEARCH,
                            arguments = listOf(
                                navArgument("surah") { type = NavType.IntType; defaultValue = -1 },
                                navArgument("query") { type = NavType.StringType; defaultValue = "" }
                            )
                        ) { entry ->
                            val surahArg = entry.arguments?.getInt("surah")?.takeIf { it in 1..114 }
                            val queryArg = entry.arguments?.getString("query")?.takeIf { it.isNotBlank() }
                            SearchScreen(
                                container = container,
                                filterSurahId = surahArg,
                                initialQuery = queryArg,
                                onBack = { navController.popBackStack() },
                                onOpenHit = { surah, ayah, page ->
                                    navController.navigate(Routes.reader(surah, ayah, page, highlight = false))
                                },
                                onOpenHadith = { bookId, hadithNum ->
                                    navController.navigate(Routes.hadith(bookId, hadithNum)) {
                                        popUpTo(Routes.HOME) { saveState = true }
                                        launchSingleTop = true
                                    }
                                }
                            )
                        }

                        composable(Routes.BOOKMARKS) {
                            BookmarksScreen(
                                container = container,
                                onBack = { navController.popBackStack() },
                                onOpenReader = { surah, ayah, page ->
                                    navController.navigate(Routes.reader(surah, ayah, page))
                                }
                            )
                        }

                        composable(Routes.NOTES) {
                            NotesScreen(
                                container = container,
                                onBack = { navController.popBackStack() },
                                onOpenReader = { surah, ayah, page ->
                                    navController.navigate(Routes.reader(surah, ayah, page))
                                }
                            )
                        }

                        composable(
                            route = Routes.AUDIO_HOME,
                            arguments = listOf(
                                navArgument("promptSurah") { type = NavType.IntType; defaultValue = -1 }
                            )
                        ) { entry ->
                            val prompt = entry.arguments?.getInt("promptSurah")?.takeIf { it in 1..114 }
                            AudioHomeScreen(
                                container = container,
                                promptSurahId = prompt,
                                onBack = { navController.popBackStack() },
                                onOpenReciters = { navController.navigate(Routes.RECITER) },
                                onOpenPlayer = { navController.navigate(Routes.AUDIO_PLAYER) },
                                onOpenDownloads = { navController.navigate(Routes.DOWNLOADS) },
                                onOpenWordByWord = { navController.navigate(Routes.wordByWord(prompt ?: 1)) }
                            )
                        }

                        composable(Routes.AUDIO_PLAYER) {
                            AudioPlayerScreen(
                                container = container,
                                onMinimize = { navController.popBackStack() }
                            )
                        }

                        composable(Routes.DOWNLOADS) {
                            DownloadsScreen(
                                container = container,
                                onBack = { navController.popBackStack() },
                                onOpenReciters = { navController.navigate(Routes.RECITER) },
                                onOpenPlayer = { navController.navigate(Routes.AUDIO_PLAYER) }
                            )
                        }

                        composable(Routes.RECITER) {
                            ReciterScreen(
                                container = container,
                                onBack = { navController.popBackStack() }
                            )
                        }

                        composable(Routes.SETTINGS) {
                            SettingsScreen(
                                container = container,
                                onBack = { navController.popBackStack() },
                                onOpenReciter = { navController.navigate(Routes.RECITER) },
                                onOpenDownloads = { navController.navigate(Routes.DOWNLOADS) },
                                onOpenTranslation = { navController.navigate(Routes.TRANSLATION) },
                                onOpenCalculationMethod = { navController.navigate(Routes.CALCULATION_METHOD) },
                                onOpenAbout = { navController.navigate(Routes.ABOUT) }
                            )
                        }

                        composable(Routes.TRANSLATION) {
                            TranslationScreen(
                                container = container,
                                onBack = { navController.popBackStack() }
                            )
                        }

                        composable(Routes.CALCULATION_METHOD) {
                            CalculationMethodScreen(
                                container = container,
                                onBack = { navController.popBackStack() }
                            )
                        }

                        composable(Routes.ABOUT) {
                            AboutScreen(
                                container = container,
                                onBack = { navController.popBackStack() }
                            )
                        }

                        composable(Routes.SEHRI_IFTAR) {
                            SehriIftarScreen(
                                container = container,
                                onBack = { navController.popBackStack() }
                            )
                        }

                        composable(Routes.NAMES_OF_ALLAH) {
                            NamesOfAllahScreen(onBack = { navController.popBackStack() })
                        }

                        composable(Routes.DUROODS) {
                            DuroodsScreen(onBack = { navController.popBackStack() })
                        }

                        composable(Routes.DAILY_DUAS) {
                            DailyDuasScreen(
                                container = container,
                                onBack = { navController.popBackStack() }
                            )
                        }

                        composable(Routes.TASBIH) {
                            TasbihScreen(
                                container = container,
                                onBack = { navController.popBackStack() }
                            )
                        }

                        composable(Routes.QADA_TRACKER) {
                            QadaTrackerScreen(
                                container = container,
                                onBack = { navController.popBackStack() }
                            )
                        }

                        composable(Routes.WALLPAPERS) {
                            WallpapersScreen(
                                container = container,
                                onBack = { navController.popBackStack() }
                            )
                        }

                        composable(Routes.RINGTONES) {
                            RingtonesScreen(onBack = { navController.popBackStack() })
                        }

                        composable(Routes.HIJRI_CALENDAR) {
                            HijriCalendarScreen(onBack = { navController.popBackStack() })
                        }

                        composable(Routes.ZAKAT) {
                            ZakatCalculatorScreen(onBack = { navController.popBackStack() })
                        }

                        composable(
                            route = Routes.WORD_BY_WORD,
                            arguments = listOf(
                                navArgument("surah") { type = NavType.IntType; defaultValue = 1 }
                            )
                        ) { entry ->
                            val surah = entry.arguments?.getInt("surah") ?: 1
                            com.example.feature.recitation.WordByWordRecitationScreen(
                                container = container,
                                initialSurahId = surah,
                                onBack = { navController.popBackStack() }
                            )
                        }
                    }
                }
                if (showBottomChrome) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth(),
                        contentAlignment = Alignment.BottomCenter
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 580.dp)
                        ) {
                            MiniPlayerBar(
                                state = audioState,
                                isArabicUi = isArabic,
                                onOpenPlayer = { navController.navigate(Routes.AUDIO_PLAYER) },
                                onTogglePlay = { container.audioController.togglePlayPause() },
                                onStop = { container.audioController.stop() }
                            )
                            BottomTabBar(
                                tabs = tabs,
                                selectedRoute = currentRoute ?: Routes.HOME,
                                homeIsScrollToTop = currentRoute == Routes.HOME && homeScrolledDown,
                                quranIsScrollToTop = currentRoute == Routes.QURAN && quranScrolledDown,
                                onSelect = { tab ->
                                    if (tab.route == Routes.HOME && currentRoute == Routes.HOME && homeScrolledDown) {
                                        homeScrollToTopSignal += 1
                                    } else if (tab.route == Routes.QURAN && currentRoute == Routes.QURAN && quranScrolledDown) {
                                        quranScrollToTopSignal += 1
                                    } else if (tab.route != currentRoute) {
                                        val targetRoute = if (tab.route == Routes.HADITH) Routes.hadith() else tab.route
                                        runCatching {
                                            navController.navigate(targetRoute) {
                                                popUpTo(Routes.HOME) {
                                                    saveState = true
                                                }
                                                launchSingleTop = true
                                                restoreState = true
                                            }
                                        }
                                    }
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}
