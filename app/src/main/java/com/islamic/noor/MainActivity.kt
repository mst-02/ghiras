package com.islamic.noor

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.islamic.noor.data.repository.QuranRepository
import com.islamic.noor.data.repository.UserRepository
import com.islamic.noor.domain.model.AppThemeMode
import com.islamic.noor.ui.azkar.AzkarScreen
import com.islamic.noor.ui.azkar.DailyWirdAzkarScreen
import com.islamic.noor.ui.charity.GoodDeedsScreen
import com.islamic.noor.ui.components.AppTopBar
import com.islamic.noor.ui.components.ModernAppBottomNav
import com.islamic.noor.ui.contest.ContestScreen
import com.islamic.noor.ui.duas.DuasScreen
import com.islamic.noor.ui.hadith.HadithScreen
import com.islamic.noor.ui.home.HomeScreen
import com.islamic.noor.ui.khatmah.GroupKhatmahScreen
import com.islamic.noor.ui.navigation.Screen
import com.islamic.noor.ui.night.NightModeScreen
import com.islamic.noor.ui.profile.ProfileScreen
import com.islamic.noor.ui.qibla.QiblaScreen
import com.islamic.noor.ui.quran.QuranScreen
import com.islamic.noor.ui.quran.SurahDetailScreen
import com.islamic.noor.ui.tasbeeh.TasbeehScreen
import com.islamic.noor.ui.theme.NoorTheme
import com.islamic.noor.util.AppReleaseInfo
import com.islamic.noor.util.AppUpdateManager
import com.islamic.noor.util.GhirasUpdateDialog

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        QuranRepository.initialize(this)
        setContent {
            val userProfile by UserRepository.instance.userProfile.collectAsState()
            val isDark = when (userProfile.appTheme) {
                AppThemeMode.LIGHT -> false
                AppThemeMode.DARK -> true
                AppThemeMode.SYSTEM -> isSystemInDarkTheme()
            }
            NoorTheme(darkTheme = isDark) {
                MainApp()
            }
        }
    }
}

@Composable
fun MainApp() {
    val context = LocalContext.current
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route

    // In-App Auto-Update Checker State
    var availableUpdate by remember { mutableStateOf<AppReleaseInfo?>(null) }

    LaunchedEffect(Unit) {
        try {
            val pInfo = context.packageManager.getPackageInfo(context.packageName, 0)
            val currentVersion = pInfo.versionName ?: "1.3.0"
            val update = AppUpdateManager.checkLatestRelease(currentVersion)
            if (update != null) {
                availableUpdate = update
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    if (availableUpdate != null) {
        GhirasUpdateDialog(
            releaseInfo = availableUpdate!!,
            onDismiss = { availableUpdate = null }
        )
    }

    var subCategoryTitle by remember { mutableStateOf<String?>(null) }
    var subCategoryBackAction by remember { mutableStateOf<(() -> Unit)?>(null) }

    LaunchedEffect(currentRoute) {
        subCategoryTitle = null
        subCategoryBackAction = null
    }

    // Intercept hardware/system back button when inside a subcategory
    BackHandler(enabled = subCategoryBackAction != null) {
        subCategoryBackAction?.invoke()
        subCategoryBackAction = null
        subCategoryTitle = null
    }

    val screenTitle = when {
        currentRoute == Screen.Home.route -> "غِراس"
        currentRoute == Screen.Contest.route -> "مسابقة الأسبوع"
        currentRoute == Screen.Profile.route -> "الملف الشخصي والإعدادات"
        currentRoute == Screen.Quran.route -> "المصحف الشريف"
        currentRoute?.startsWith("surah_detail") == true -> "تلاوة القرآن"
        currentRoute?.startsWith("daily_wird_azkar") == true -> "ورد الأذكار اليومي"
        currentRoute == Screen.Azkar.route -> "الأذكار وحصن المسلم"
        currentRoute == Screen.Qibla.route -> "اتجاه القبلة ومواقيت الصلاة"
        currentRoute == Screen.Tasbeeh.route -> "السبحة"
        currentRoute == Screen.Duas.route -> "الأدعية المباركة"
        currentRoute == Screen.Hadith.route -> "الأحاديث النبوية الشريفة"
        currentRoute == Screen.GoodDeeds.route -> "غراس الخير وثوابها"
        currentRoute == Screen.GroupKhatmah.route -> "الختمة الجماعية"
        else -> "غِراس"
    }

    val isRootScreen = currentRoute == Screen.Home.route ||
            currentRoute == Screen.Contest.route ||
            currentRoute == Screen.Profile.route

    val backDispatcher = androidx.activity.compose.LocalOnBackPressedDispatcherOwner.current?.onBackPressedDispatcher

    Scaffold(
        topBar = {
            if (currentRoute?.startsWith("surah_detail") != true && currentRoute?.startsWith("daily_wird_azkar") != true) {
                AppTopBar(
                    title = subCategoryTitle ?: screenTitle,
                    onBackClick = if (!isRootScreen || subCategoryBackAction != null) {
                        {
                            if (subCategoryBackAction != null) {
                                subCategoryBackAction?.invoke()
                                subCategoryBackAction = null
                                subCategoryTitle = null
                            } else {
                                navController.popBackStack()
                            }
                        }
                    } else null
                )
            }
        },
        bottomBar = {
            if (currentRoute?.startsWith("surah_detail") != true) {
                ModernAppBottomNav(
                    currentRoute = currentRoute,
                    onNavigate = { route ->
                        if (route == Screen.Home.route) {
                            navController.popBackStack(Screen.Home.route, inclusive = false)
                        } else {
                            navController.navigate(route) {
                                popUpTo(Screen.Home.route) {
                                    saveState = true
                                }
                                launchSingleTop = true
                                restoreState = true
                            }
                        }
                    }
                )
            }
        },
        modifier = Modifier.fillMaxSize()
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = Screen.Home.route,
            modifier = Modifier.padding(innerPadding)
        ) {
            composable(Screen.Home.route) {
                HomeScreen(
                    onNavigate = { route -> navController.navigate(route) }
                )
            }

            composable(Screen.Contest.route) {
                ContestScreen()
            }

            composable(Screen.Profile.route) {
                ProfileScreen()
            }

            composable(Screen.Quran.route) {
                QuranScreen(
                    onSurahClick = { surahId ->
                        navController.navigate(Screen.SurahDetail.createRoute(surahId))
                    }
                )
            }

            composable(
                route = Screen.SurahDetail.route,
                arguments = listOf(
                    navArgument("surahId") { type = NavType.IntType },
                    navArgument("initialVerse") {
                        type = NavType.IntType
                        defaultValue = 1
                    }
                )
            ) { backStackEntry ->
                val surahId = backStackEntry.arguments?.getInt("surahId") ?: 1
                val initialVerse = backStackEntry.arguments?.getInt("initialVerse") ?: 1
                SurahDetailScreen(
                    surahId = surahId,
                    initialVerse = initialVerse,
                    onBack = { navController.popBackStack() }
                )
            }

            composable(
                route = Screen.DailyWirdAzkar.route,
                arguments = listOf(
                    navArgument("wirdId") {
                        type = NavType.StringType
                        defaultValue = ""
                    }
                )
            ) { backStackEntry ->
                val wirdId = backStackEntry.arguments?.getString("wirdId") ?: ""
                DailyWirdAzkarScreen(
                    wirdId = wirdId,
                    onBack = { navController.popBackStack() }
                )
            }

            composable(Screen.Azkar.route) {
                AzkarScreen(
                    onSubCategoryChange = { title, backAction ->
                        subCategoryTitle = title
                        subCategoryBackAction = backAction
                    }
                )
            }

            composable(Screen.Qibla.route) {
                QiblaScreen()
            }

            composable(Screen.Tasbeeh.route) {
                TasbeehScreen()
            }

            composable(Screen.Duas.route) {
                DuasScreen(
                    onBack = { navController.popBackStack() },
                    onSubCategoryChange = { title, backAction ->
                        subCategoryTitle = title
                        subCategoryBackAction = backAction
                    }
                )
            }

            composable(Screen.Hadith.route) {
                HadithScreen(
                    onBack = { navController.popBackStack() },
                    onSubCategoryChange = { title, backAction ->
                        subCategoryTitle = title
                        subCategoryBackAction = backAction
                    }
                )
            }

            composable(Screen.GoodDeeds.route) {
                GoodDeedsScreen(
                    onBack = { navController.popBackStack() }
                )
            }

            composable(Screen.GroupKhatmah.route) {
                GroupKhatmahScreen(
                    onBack = { navController.popBackStack() },
                    onOpenQuran = { surahId ->
                        navController.navigate("surah_detail/$surahId")
                    }
                )
            }
        }
    }
}
