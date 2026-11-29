package com.islamic.noor.ui.quran

import android.content.Context
import android.media.MediaPlayer
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.ClickableText
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.islamic.noor.data.repository.QuranRepository
import com.islamic.noor.data.repository.UserRepository
import com.islamic.noor.domain.model.Reciter
import com.islamic.noor.domain.model.Surah
import com.islamic.noor.domain.model.Verse
import com.islamic.noor.ui.theme.EmeraldDeep
import com.islamic.noor.ui.theme.EmeraldLight
import com.islamic.noor.ui.theme.EmeraldMedium
import com.islamic.noor.ui.theme.GoldBright
import com.islamic.noor.ui.theme.GoldChampagne
import com.islamic.noor.ui.theme.GoldDark
import com.islamic.noor.ui.theme.isDarkThemeActive
import com.islamic.noor.ui.theme.titleColor
import kotlinx.coroutines.launch

// تحويل الأرقام إلى أرقام عربية مشرقية أصيلة
fun toArabicDigits(number: Int): String {
    val arabicDigits = arrayOf('٠', '١', '٢', '٣', '٤', '٥', '٦', '٧', '٨', '٩')
    return number.toString().map { arabicDigits[it - '0'] }.joinToString("")
}

/**
 * مشغل صوتيات القرآن الكريم الفعلي
 * يشغل سورة الفاتحة كاملاً بدون إنترنت (أوفلاين) بصوت الشيخ الحصري
 * ويشغل بقية السور عبر سحابة EveryAyah المعتمدة ويدعم الانتقال التلقائي بين الآيات
 */
class QuranAudioPlayer(private val context: Context) {
    private var mediaPlayer: MediaPlayer? = null
    var onCompletion: (() -> Unit)? = null
    var onError: ((String) -> Unit)? = null

    fun playAyah(surahId: Int, ayahNumber: Int) {
        stop()
        try {
            val mp = MediaPlayer()
            mediaPlayer = mp
            if (surahId == 1 && ayahNumber in 1..7) {
                // تشغيل محلي بدون إنترنت من ملفات التطبيق لسورة الفاتحة
                val fileName = String.format("audio/husary/001%03d.mp3", ayahNumber)
                val afd = context.assets.openFd(fileName)
                mp.setDataSource(afd.fileDescriptor, afd.startOffset, afd.length)
                afd.close()
            } else {
                // بث مباشر من شبكة تلاوات القرآن الكريم
                val url = String.format("https://everyayah.com/data/Husary_128kbps/%03d%03d.mp3", surahId, ayahNumber)
                mp.setDataSource(url)
            }

            mp.setOnPreparedListener {
                try {
                    it.start()
                } catch (_: Exception) {}
            }
            mp.setOnCompletionListener {
                onCompletion?.invoke()
            }
            mp.setOnErrorListener { _, what, extra ->
                onError?.invoke("تعذر تشغيل الصوت (رمز: $what-$extra)")
                true
            }
            mp.prepareAsync()
        } catch (e: Exception) {
            e.printStackTrace()
            onError?.invoke(e.localizedMessage ?: "خطأ في تشغيل الصوت")
        }
    }

    fun pause() {
        try {
            if (mediaPlayer?.isPlaying == true) {
                mediaPlayer?.pause()
            }
        } catch (_: Exception) {}
    }

    fun resume() {
        try {
            mediaPlayer?.start()
        } catch (_: Exception) {}
    }

    fun stop() {
        try {
            if (mediaPlayer != null) {
                if (mediaPlayer?.isPlaying == true) {
                    mediaPlayer?.stop()
                }
                mediaPlayer?.release()
            }
        } catch (_: Exception) {}
        mediaPlayer = null
    }
}

// قائمة القراء المعتمدين والمصرح بتلاواتهم وقفاً خيرياً
val ClientApprovedReciters = listOf(
    Reciter("sh_husary", "الشيخ محمود خليل الحصري", "المصحف المعلم المرتل (وقف خيري متاح)", isLocalSheikh = false),
    Reciter("sh_abdelhalim", "الشيخ عبد الحليم", "تلاوة خاشعة وندية", isLocalSheikh = true),
    Reciter("sh_rabie", "الشيخ ربيع", "قراءة متقنة ومجودة بأحكام التجويد", isLocalSheikh = true),
    Reciter("sh_fawzy", "الشيخ فوزي", "صوت عذب ومؤثر من القلب", isLocalSheikh = true),
    Reciter("sh_doghim", "الشيخ دغيم", "تلاوة وقورة وهادئة", isLocalSheikh = true)
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SurahDetailScreen(
    surahId: Int,
    initialVerse: Int = 1,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    repository: QuranRepository = remember { QuranRepository() },
    userRepository: UserRepository = remember { UserRepository.instance }
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val allSurahs = QuranRepository.SURAH_LIST

    var currentSurahId by remember(surahId) { mutableIntStateOf(surahId) }
    val currentSurah = remember(currentSurahId) {
        allSurahs.firstOrNull { it.id == currentSurahId } ?: allSurahs[0]
    }
    val userProfile by userRepository.userProfile.collectAsState()

    // نمط العرض: 0 = آيات وتفسير، 1 = قراءة متصلة (مصحف)
    var displayModeIndex by remember { mutableIntStateOf(1) }
    // طريقة التصفح: 0 = التمرير الرأسي للقرآن كاملاً، 1 = تقليب صفحات المصحف الشريف 604
    var scrollModeIndex by remember { mutableIntStateOf(0) }

    var fontSize by remember { mutableFloatStateOf(24f) }
    var lineSpacingMultiplier by remember { mutableFloatStateOf(1.8f) }
    var showDisplayControls by remember { mutableStateOf(false) }

    val bgColor = MaterialTheme.colorScheme.background
    val textColor = MaterialTheme.colorScheme.onBackground

    // حالة تحديد الآية وموضع الحفظ
    var selectedVerseNum by remember { mutableStateOf<Int?>(null) }

    // مشغل الصوت للشيخ الحصري آية بآية
    val audioPlayer = remember { QuranAudioPlayer(context) }
    var selectedReciter by remember { mutableStateOf(ClientApprovedReciters[0]) }
    var isPlaying by remember { mutableStateOf(false) }
    var isSingleAyahMode by remember { mutableStateOf(false) }
    var currentPlayingVerse by remember { mutableStateOf<Int?>(null) }
    var showRecitersDialog by remember { mutableStateOf(false) }

    // إعداد مستمع انتهاء تلاوة الآية للانتقال للآية التالية تلقائياً
    DisposableEffect(Unit) {
        audioPlayer.onCompletion = {
            if (isSingleAyahMode) {
                isPlaying = false
                isSingleAyahMode = false
            } else {
                val next = (currentPlayingVerse ?: 1) + 1
                val maxAyahs = currentSurah.versesCount
                if (next <= maxAyahs) {
                    currentPlayingVerse = next
                    selectedVerseNum = next
                    audioPlayer.playAyah(currentSurahId, next)
                } else {
                    if (currentSurahId < 114) {
                        currentSurahId++
                        currentPlayingVerse = 1
                        selectedVerseNum = 1
                        audioPlayer.playAyah(currentSurahId, 1)
                    } else {
                        isPlaying = false
                        currentPlayingVerse = null
                    }
                }
            }
        }
        audioPlayer.onError = { msg ->
            isPlaying = false
            isSingleAyahMode = false
            currentPlayingVerse = null
            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
        }
        onDispose {
            audioPlayer.stop()
        }
    }

    // تشغيل / إيقاف التلاوة للسورة كاملة من أولها عبر الزر السفلي
    fun togglePlayPause() {
        if (isPlaying) {
            audioPlayer.pause()
            isPlaying = false
        } else {
            isSingleAyahMode = false // وضع تلاوة السورة كاملة متواصلة
            val targetSurah = currentSurahId
            val startAyah = 1 // دائماً يبدأ من بداية السورة (الآية 1) للزر السفلي
            currentPlayingVerse = startAyah
            selectedVerseNum = startAyah
            isPlaying = true
            audioPlayer.playAyah(targetSurah, startAyah)
            Toast.makeText(
                context,
                "جاري تلاوة سورة ${currentSurah.nameArabic} كاملة من أولها بصوت ${selectedReciter.name}...",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    fun onVerseTapped(vNum: Int, surahForVerse: Int = currentSurahId) {
        currentSurahId = surahForVerse
        if (isPlaying) {
            currentPlayingVerse = vNum
            selectedVerseNum = vNum
            audioPlayer.playAyah(surahForVerse, vNum)
        } else {
            selectedVerseNum = if (selectedVerseNum == vNum) null else vNum
        }
    }

    fun onSaveBookmark(vNum: Int, surahForVerse: Int = currentSurahId) {
        val s = allSurahs.firstOrNull { it.id == surahForVerse } ?: currentSurah
        userRepository.saveBookmark(s.id, s.nameArabic, vNum)
        Toast.makeText(context, "تم حفظ موضع القراءة: سورة ${s.nameArabic}، الآية ${toArabicDigits(vNum)} ✨", Toast.LENGTH_SHORT).show()
    }

    // Scroll state for continuous vertical reading of all 114 Surahs
    val verticalListState = rememberLazyListState(
        initialFirstVisibleItemIndex = (surahId - 1).coerceIn(0, 113)
    )

    LaunchedEffect(initialVerse) {
        if (initialVerse > 1) {
            selectedVerseNum = initialVerse
            val surahIndex = (surahId - 1).coerceIn(0, 113)
            verticalListState.scrollToItem(surahIndex)
        }
    }

    // Dynamic Surah detection as user scrolls vertically
    val visibleSurahIndex by remember {
        derivedStateOf { verticalListState.firstVisibleItemIndex.coerceIn(0, 113) }
    }
    val currentViewingSurah = if (scrollModeIndex == 0) allSurahs[visibleSurahIndex] else currentSurah

    Box(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(bgColor)
                .padding(bottom = 76.dp)
        ) {
            // الشريط العلوي الفاخر
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "المصحف الشريف",
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            fontSize = 17.sp
                        )
                        Text(
                            text = "سورة ${currentViewingSurah.nameArabic} • ${currentViewingSurah.revelationType} • ${currentViewingSurah.versesCount} آيات • ص ${currentViewingSurah.pageNumber}",
                            style = MaterialTheme.typography.labelSmall,
                            color = GoldChampagne
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = {
                        audioPlayer.stop()
                        onBack()
                    }) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "رجوع",
                            tint = Color.White
                        )
                    }
                },
                actions = {
                    IconButton(onClick = { showDisplayControls = !showDisplayControls }) {
                        Icon(
                            imageVector = Icons.Default.Menu,
                            contentDescription = "خيارات القراءة والعرض",
                            tint = if (showDisplayControls) GoldBright else Color.White
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = EmeraldDeep)
            )

            // لوحة خيارات القراءة والعرض المتقدمة
            AnimatedVisibility(visible = showDisplayControls) {
                Card(
                    shape = RoundedCornerShape(bottomStart = 20.dp, bottomEnd = 20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
                    border = BorderStroke(1.dp, GoldChampagne.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Menu, contentDescription = null, tint = GoldDark, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("خيارات القراءة والعرض", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = titleColor())
                            }
                            IconButton(
                                onClick = { showDisplayControls = false },
                                modifier = Modifier.size(28.dp)
                            ) {
                                Icon(Icons.Default.Close, contentDescription = "إغلاق", tint = titleColor(), modifier = Modifier.size(18.dp))
                            }
                        }

                        // نمط القراءة
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("نمط القراءة:", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                ModeChoiceChip(
                                    label = "قراءة متصلة (مصحف)",
                                    isSelected = displayModeIndex == 1,
                                    onClick = { displayModeIndex = 1 }
                                )
                                ModeChoiceChip(
                                    label = "آيات وتفسير",
                                    isSelected = displayModeIndex == 0,
                                    onClick = { displayModeIndex = 0 }
                                )
                            }
                        }

                        // طريقة التصفح (رأسي كامل vs تقليب صفحات)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("طريقة التصفح:", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                ModeChoiceChip(
                                    label = "تمرير رأسي (كامل)",
                                    isSelected = scrollModeIndex == 0,
                                    onClick = { scrollModeIndex = 0 }
                                )
                                ModeChoiceChip(
                                    label = "تقليب الصفحات (3D)",
                                    isSelected = scrollModeIndex == 1,
                                    onClick = { scrollModeIndex = 1 }
                                )
                            }
                        }

                        // حجم الخط
                        Column {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("حجم الخط: ${fontSize.toInt()}sp", fontSize = 12.sp, fontWeight = FontWeight.Medium)
                                Text("تباعد الأسطر: ${String.format("%.1f", lineSpacingMultiplier)}x", fontSize = 12.sp, fontWeight = FontWeight.Medium)
                            }
                            Slider(
                                value = fontSize,
                                onValueChange = { fontSize = it },
                                valueRange = 18f..38f,
                                colors = SliderDefaults.colors(
                                    thumbColor = GoldChampagne,
                                    activeTrackColor = GoldChampagne,
                                    inactiveTrackColor = MaterialTheme.colorScheme.surfaceVariant
                                )
                            )
                        }
                    }
                }
            }

            // منطقة العرض الرئيسية
            if (scrollModeIndex == 1) {
                // ==========================================
                // 1. تقليب الصفحات 3D عبر 604 صفحات كاملة
                // ==========================================
                val initialPage = remember(currentSurah) { ((currentSurah.pageNumber) - 1).coerceIn(0, 603) }
                val pagerState = rememberPagerState(initialPage = initialPage, pageCount = { 604 })

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "اسحب يميناً ويساراً لتقليب صفحات المصحف الشريف",
                            fontSize = 11.sp,
                            color = GoldChampagne,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "صفحة ${toArabicDigits(pagerState.currentPage + 1)} من ٦٠٤",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    HorizontalPager(
                        state = pagerState,
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                    ) { pageIndex ->
                        val pageOffset = ((pagerState.currentPage - pageIndex) + pagerState.currentPageOffsetFraction)
                        val currPageNum = pageIndex + 1
                        val rawPageVerses = remember(currPageNum) {
                            repository.getVersesForPage(currPageNum)
                        }

                        val pageVerses = remember(rawPageVerses) {
                            rawPageVerses.map { pv ->
                                Verse(
                                    id = pv.verseNumber,
                                    verseNumber = pv.verseNumber,
                                    textUthmani = pv.textUthmani,
                                    tafseerShort = "بيان وتدبر الآية الكريمة في الصفحة $currPageNum.",
                                    page = currPageNum
                                )
                            }
                        }

                        val firstSurahName = rawPageVerses.firstOrNull()?.surahArabic ?: currentSurah.nameArabic

                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer {
                                    cameraDistance = 14 * density
                                    rotationY = (-pageOffset.coerceIn(-1f, 1f) * 90f)
                                    alpha = 1f - kotlin.math.abs(pageOffset).coerceIn(0f, 0.45f)
                                    transformOrigin = if (pageOffset > 0) {
                                        androidx.compose.ui.graphics.TransformOrigin(0f, 0.5f)
                                    } else {
                                        androidx.compose.ui.graphics.TransformOrigin(1f, 0.5f)
                                    }
                                }
                                .padding(horizontal = 2.dp, vertical = 2.dp)
                        ) {
                            // إطار الصفحة الزخرفي المطابق لمصحف المدينة
                            Card(
                                shape = RoundedCornerShape(18.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
                                border = BorderStroke(1.5.dp, GoldChampagne.copy(alpha = 0.55f)),
                                modifier = Modifier.fillMaxSize()
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(horizontal = 14.dp, vertical = 10.dp)
                                        .verticalScroll(rememberScrollState()),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    // ترويسة الصفحة بالأعلى
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(bottom = 6.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "سورة $firstSurahName",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = GoldDark
                                        )
                                        Text(
                                            text = "صفحة ${toArabicDigits(currPageNum)}",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = GoldDark
                                        )
                                    }

                                    // فواصل السور الجديدة داخل الصفحة
                                    val newSurahsOnPage = rawPageVerses.filter { it.isFirstVerseOfSurah }
                                    if (newSurahsOnPage.isNotEmpty()) {
                                        for (ns in newSurahsOnPage) {
                                            LuxurySurahHeader(surahName = ns.surahArabic)
                                            if (ns.surahId != 9 && ns.surahId != 1) {
                                                BasmalahBanner()
                                                Spacer(modifier = Modifier.height(8.dp))
                                            }
                                        }
                                    } else if (currPageNum == 1) {
                                        LuxurySurahHeader(surahName = "الفاتحة")
                                    }

                                    if (displayModeIndex == 1) {
                                        ContinuousMushafFlow(
                                            verses = pageVerses,
                                            bookmarkedVerseNumber = if (userProfile.lastReadSurahId == currentSurahId) userProfile.lastReadVerseNumber else null,
                                            selectedVerseNumber = selectedVerseNum,
                                            playingVerseNumber = currentPlayingVerse,
                                            fontSize = fontSize,
                                            lineSpacingMultiplier = lineSpacingMultiplier,
                                            textColor = textColor,
                                            onVerseClick = { onVerseTapped(it, rawPageVerses.firstOrNull()?.surahId ?: currentSurahId) }
                                        )
                                    } else {
                                        for (verse in pageVerses) {
                                            val isBookmarked = userProfile.lastReadSurahId == currentSurahId && userProfile.lastReadVerseNumber == verse.verseNumber
                                            val isSelected = selectedVerseNum == verse.verseNumber
                                            val isItemPlaying = currentPlayingVerse == verse.verseNumber
                                            VerseCardItem(
                                                verse = verse,
                                                isBookmarked = isBookmarked,
                                                isSelected = isSelected,
                                                isPlaying = isItemPlaying,
                                                fontSize = fontSize,
                                                lineSpacingMultiplier = lineSpacingMultiplier,
                                                textColor = textColor,
                                                onVerseClick = { onVerseTapped(verse.verseNumber, rawPageVerses.firstOrNull()?.surahId ?: currentSurahId) }
                                            )
                                            Spacer(modifier = Modifier.height(6.dp))
                                        }
                                    }

                                    Spacer(modifier = Modifier.height(14.dp))

                                    // رقم الصفحة بالمنتصف
                                    Text(
                                        text = "— ${toArabicDigits(currPageNum)} —",
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = GoldDark
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                }
                            }
                        }
                    }
                }
            } else {
                // ==========================================
                // 2. التمرير الرأسي للقرآن كاملاً (114 سورة ورا بعضها)
                // ==========================================
                LazyColumn(
                    state = verticalListState,
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(allSurahs, key = { it.id }) { s ->
                        val sVerses = remember(s.id) {
                            repository.getVersesForSurahSync(s.id)
                        }

                        Card(
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                            border = BorderStroke(1.dp, GoldChampagne.copy(alpha = 0.35f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp)
                            ) {
                                // إطار زخرفي فاخر لبداية السورة
                                LuxurySurahHeader(
                                    surahName = s.nameArabic,
                                    revelationType = s.revelationType,
                                    versesCount = s.versesCount,
                                    pageNumber = s.pageNumber
                                )

                                if (s.id != 9 && s.id != 1) {
                                    Spacer(modifier = Modifier.height(10.dp))
                                    BasmalahBanner()
                                    Spacer(modifier = Modifier.height(12.dp))
                                } else {
                                    Spacer(modifier = Modifier.height(10.dp))
                                }

                                if (displayModeIndex == 1) {
                                    ContinuousMushafFlow(
                                        verses = sVerses,
                                        bookmarkedVerseNumber = if (userProfile.lastReadSurahId == s.id) userProfile.lastReadVerseNumber else null,
                                        selectedVerseNumber = if (currentSurahId == s.id) selectedVerseNum else null,
                                        playingVerseNumber = if (currentSurahId == s.id && isPlaying) currentPlayingVerse else null,
                                        fontSize = fontSize,
                                        lineSpacingMultiplier = lineSpacingMultiplier,
                                        textColor = textColor,
                                        onVerseClick = { vNum ->
                                            onVerseTapped(vNum, s.id)
                                        }
                                    )
                                } else {
                                    for (verse in sVerses) {
                                        val isBookmarked = userProfile.lastReadSurahId == s.id && userProfile.lastReadVerseNumber == verse.verseNumber
                                        val isSelected = currentSurahId == s.id && selectedVerseNum == verse.verseNumber
                                        val isItemPlaying = currentSurahId == s.id && currentPlayingVerse == verse.verseNumber
                                        VerseCardItem(
                                            verse = verse,
                                            isBookmarked = isBookmarked,
                                            isSelected = isSelected,
                                            isPlaying = isItemPlaying,
                                            fontSize = fontSize,
                                            lineSpacingMultiplier = lineSpacingMultiplier,
                                            textColor = textColor,
                                            onVerseClick = { onVerseTapped(verse.verseNumber, s.id) }
                                        )
                                        Spacer(modifier = Modifier.height(6.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // ==========================================
        // الشريط العائم عند تحديد آية معينة
        // ==========================================
        AnimatedVisibility(
            visible = selectedVerseNum != null,
            enter = slideInVertically(initialOffsetY = { it / 2 }) + fadeIn(),
            exit = slideOutVertically(targetOffsetY = { it / 2 }) + fadeOut(),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 84.dp, start = 14.dp, end = 14.dp)
        ) {
            val vNum = selectedVerseNum ?: 1
            val isCurrentSaved = userProfile.lastReadSurahId == currentSurahId && userProfile.lastReadVerseNumber == vNum

            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 6.dp),
                border = BorderStroke(1.5.dp, GoldBright)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            shape = CircleShape,
                            color = if (isCurrentSaved) GoldBright else EmeraldLight,
                            modifier = Modifier.size(32.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = toArabicDigits(vNum),
                                    color = if (isCurrentSaved) Color.Black else EmeraldDeep,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text(
                                text = "الآية ${toArabicDigits(vNum)} محددة",
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp,
                                color = titleColor()
                            )
                            if (isCurrentSaved) {
                                Text(
                                    text = "موضع الحفظ الحالي ✨",
                                    fontSize = 10.sp,
                                    color = GoldDark,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        // زر الاستماع / الإيقاف للآية المحددة (يتحول بين Play و Pause)
                        val isThisVersePlaying = isPlaying && currentPlayingVerse == vNum
                        Button(
                            onClick = {
                                if (isThisVersePlaying) {
                                    audioPlayer.pause()
                                    isPlaying = false
                                } else {
                                    isSingleAyahMode = true
                                    currentPlayingVerse = vNum
                                    isPlaying = true
                                    audioPlayer.playAyah(currentSurahId, vNum)
                                    Toast.makeText(context, "جاري تلاوة الآية ${toArabicDigits(vNum)} بصوت الشيخ الحصري...", Toast.LENGTH_SHORT).show()
                                }
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isThisVersePlaying) GoldChampagne else EmeraldDeep
                            ),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Icon(
                                imageVector = if (isThisVersePlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                contentDescription = if (isThisVersePlaying) "إيقاف" else "استماع",
                                tint = if (isThisVersePlaying) EmeraldDeep else GoldBright,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(3.dp))
                            Text(
                                text = if (isThisVersePlaying) "إيقاف" else "استماع",
                                color = if (isThisVersePlaying) EmeraldDeep else Color.White,
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp
                            )
                        }

                        Spacer(modifier = Modifier.width(6.dp))

                        // زر حفظ موضع الحفظ
                        Button(
                            onClick = { onSaveBookmark(vNum) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isCurrentSaved) GoldBright else GoldChampagne
                            ),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Icon(Icons.Default.Bookmark, contentDescription = null, tint = EmeraldDeep, modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = if (isCurrentSaved) "الموضع محفوظ" else "حفظ الموضع",
                                color = EmeraldDeep,
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp
                            )
                        }

                        Spacer(modifier = Modifier.width(6.dp))

                        // إلغاء التحديد
                        IconButton(
                            onClick = { selectedVerseNum = null },
                            modifier = Modifier.size(30.dp)
                        ) {
                            Icon(Icons.Default.Close, contentDescription = "إلغاء التحديد", tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f))
                        }
                    }
                }
            }
        }

        // ==========================================
        // الشريط السفلي لتشغيل الصوت الفعلي (الشيخ الحصري آية بآية)
        // ==========================================
        Card(
            shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
            colors = CardDefaults.cardColors(containerColor = EmeraldDeep),
            elevation = CardDefaults.cardElevation(defaultElevation = 8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    // زر التراجع للآية السابقة
                    IconButton(
                        onClick = {
                            val prev = ((currentPlayingVerse ?: selectedVerseNum ?: 1) - 1).coerceAtLeast(1)
                            currentPlayingVerse = prev
                            selectedVerseNum = prev
                            if (isPlaying) audioPlayer.playAyah(currentSurahId, prev)
                        },
                        modifier = Modifier.size(34.dp)
                    ) {
                        Icon(Icons.Default.SkipPrevious, contentDescription = "الآية السابقة", tint = GoldChampagne, modifier = Modifier.size(20.dp))
                    }

                    // زر تشغيل / إيقاف التلاوة
                    Surface(
                        shape = CircleShape,
                        color = GoldChampagne,
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .clickable { togglePlayPause() }
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                contentDescription = if (isPlaying) "إيقاف مؤقت" else "استماع",
                                tint = EmeraldDeep,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                    }

                    // زر الانتقال للآية التالية
                    IconButton(
                        onClick = {
                            val maxAyahs = currentSurah.versesCount
                            val next = ((currentPlayingVerse ?: selectedVerseNum ?: 1) + 1).coerceAtMost(maxAyahs)
                            currentPlayingVerse = next
                            selectedVerseNum = next
                            if (isPlaying) audioPlayer.playAyah(currentSurahId, next)
                        },
                        modifier = Modifier.size(34.dp)
                    ) {
                        Icon(Icons.Default.SkipNext, contentDescription = "الآية التالية", tint = GoldChampagne, modifier = Modifier.size(20.dp))
                    }

                    Spacer(modifier = Modifier.width(6.dp))

                    Column {
                        Text(
                            text = if (isPlaying) {
                                if (currentPlayingVerse != null) "تلاوة الآية ${toArabicDigits(currentPlayingVerse!!)}" else "تلاوة مستمرة"
                            } else {
                                if (selectedVerseNum != null) "استماع للآية ${toArabicDigits(selectedVerseNum!!)}" else "تلاوة صوتية"
                            },
                            fontSize = 11.sp,
                            color = GoldChampagne,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = selectedReciter.name,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }
                }

                // اختيار القارئ
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Color.White.copy(alpha = 0.15f),
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { showRecitersDialog = true }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.RecordVoiceOver,
                            contentDescription = null,
                            tint = GoldChampagne,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "تغيير القارئ",
                            color = Color.White,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }

    // نافذة اختيار القراء المعتمدين
    if (showRecitersDialog) {
        AlertDialog(
            onDismissRequest = { showRecitersDialog = false },
            title = {
                Text(
                    text = "اختر القارئ المفضل",
                    fontWeight = FontWeight.Bold,
                    color = titleColor()
                )
            },
            text = {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(ClientApprovedReciters, key = { it.id }) { reciter ->
                        val isSelected = selectedReciter.id == reciter.id
                        Card(
                            shape = RoundedCornerShape(12.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = if (isSelected) (if (isDarkThemeActive()) EmeraldMedium else EmeraldLight) else MaterialTheme.colorScheme.surface
                            ),
                            border = if (isSelected) BorderStroke(1.5.dp, GoldBright) else null,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    selectedReciter = reciter
                                    showRecitersDialog = false
                                }
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(
                                        text = reciter.name,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isSelected) titleColor() else MaterialTheme.colorScheme.onSurface,
                                        fontSize = 14.sp
                                    )
                                    Text(
                                        text = reciter.title,
                                        fontSize = 11.sp,
                                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                                    )
                                }

                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = GoldChampagne.copy(alpha = 0.2f)
                                ) {
                                    Text(
                                        text = "وقف خيري متاح",
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = GoldDark,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showRecitersDialog = false }) {
                    Text("إغلاق", color = titleColor(), fontWeight = FontWeight.Bold)
                }
            }
        )
    }
}

/**
 * نص قرآني متصل بدون تفريغ أسطر كالمصحف الشريف
 * مع تمييز الآية المحددة، وموضع الحفظ، والآية التي يقرأها الشيخ حالياً (مباشرة بالصوت)
 */
@Composable
fun ContinuousMushafFlow(
    verses: List<Verse>,
    bookmarkedVerseNumber: Int?,
    selectedVerseNumber: Int?,
    playingVerseNumber: Int? = null,
    fontSize: Float,
    lineSpacingMultiplier: Float,
    textColor: Color,
    onVerseClick: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val annotatedString = remember(verses, bookmarkedVerseNumber, selectedVerseNumber, playingVerseNumber, fontSize, textColor) {
        buildAnnotatedString {
            for (verse in verses) {
                val isBookmarked = verse.verseNumber == bookmarkedVerseNumber
                val isSelected = verse.verseNumber == selectedVerseNumber
                val isPlaying = verse.verseNumber == playingVerseNumber
                val start = length

                if (isPlaying) {
                    pushStyle(
                        SpanStyle(
                            background = EmeraldDeep.copy(alpha = 0.28f),
                            fontWeight = FontWeight.Bold,
                            color = GoldBright
                        )
                    )
                } else if (isSelected) {
                    pushStyle(
                        SpanStyle(
                            background = EmeraldMedium.copy(alpha = 0.32f),
                            fontWeight = FontWeight.Bold
                        )
                    )
                } else if (isBookmarked) {
                    pushStyle(
                        SpanStyle(
                            background = GoldChampagne.copy(alpha = 0.24f),
                            fontWeight = FontWeight.Bold
                        )
                    )
                }

                append(verse.textUthmani)
                append(" ")

                // رمز نهاية الآية برقم عربي أصيل
                pushStyle(
                    SpanStyle(
                        color = if (isPlaying) GoldBright else if (isBookmarked) GoldBright else (if (isSelected) EmeraldDeep else GoldChampagne),
                        fontWeight = FontWeight.Bold,
                        fontSize = (fontSize * 0.95f).sp
                    )
                )
                append("﴿${toArabicDigits(verse.verseNumber)}﴾")
                pop()

                if (isPlaying || isSelected || isBookmarked) {
                    pop()
                }

                append(" ")

                val end = length
                addStringAnnotation(
                    tag = "VERSE",
                    annotation = "${verse.verseNumber}",
                    start = start,
                    end = end
                )
            }
        }
    }

    ClickableText(
        text = annotatedString,
        style = MaterialTheme.typography.bodyLarge.copy(
            fontSize = fontSize.sp,
            lineHeight = (fontSize * lineSpacingMultiplier).sp,
            fontWeight = FontWeight.SemiBold,
            color = textColor,
            textAlign = TextAlign.Justify
        ),
        modifier = modifier.fillMaxWidth(),
        onClick = { offset ->
            annotatedString.getStringAnnotations(tag = "VERSE", start = offset, end = offset)
                .firstOrNull()?.let { annotation ->
                    val vNum = annotation.item.toIntOrNull()
                    if (vNum != null) {
                        onVerseClick(vNum)
                    }
                }
        }
    )
}

@Composable
private fun VerseCardItem(
    verse: Verse,
    isBookmarked: Boolean,
    isSelected: Boolean,
    isPlaying: Boolean = false,
    fontSize: Float,
    lineSpacingMultiplier: Float,
    textColor: Color,
    onVerseClick: () -> Unit
) {
    var showTafseer by remember { mutableStateOf(false) }

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isPlaying) EmeraldDeep.copy(alpha = 0.18f)
            else if (isSelected) EmeraldLight.copy(alpha = 0.6f)
            else if (isBookmarked) GoldChampagne.copy(alpha = 0.12f)
            else MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = if (isSelected || isPlaying) 3.dp else 1.dp),
        border = BorderStroke(
            if (isSelected || isPlaying || isBookmarked) 1.5.dp else 1.dp,
            if (isPlaying) GoldBright else if (isSelected) EmeraldDeep else if (isBookmarked) GoldBright else MaterialTheme.colorScheme.outline.copy(alpha = 0.15f)
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onVerseClick() }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (isPlaying) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = EmeraldDeep
                    ) {
                        Row(modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text("جاري التلاوة ✨", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = GoldBright)
                        }
                    }
                } else if (isBookmarked) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = GoldChampagne.copy(alpha = 0.25f),
                        border = BorderStroke(1.dp, GoldBright)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.Bookmark, contentDescription = null, tint = GoldBright, modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("موضع الحفظ", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = GoldDark)
                        }
                    }
                } else if (isSelected) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = EmeraldDeep
                    ) {
                        Text(
                            text = "الآية محددة",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                } else {
                    Spacer(modifier = Modifier.width(1.dp))
                }

                IconButton(
                    onClick = { showTafseer = !showTafseer },
                    modifier = Modifier.size(30.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Info,
                        contentDescription = "التفسير",
                        tint = if (showTafseer) GoldChampagne else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f),
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = "${verse.textUthmani} ﴿${toArabicDigits(verse.verseNumber)}﴾",
                fontSize = fontSize.sp,
                fontWeight = FontWeight.Bold,
                lineHeight = (fontSize * lineSpacingMultiplier).sp,
                textAlign = TextAlign.Right,
                color = textColor,
                modifier = Modifier.fillMaxWidth()
            )

            AnimatedVisibility(visible = showTafseer) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp)
                ) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "التفسير الميسر: ${verse.tafseerShort}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.75f),
                        lineHeight = 20.sp
                    )
                }
            }
        }
    }
}

/**
 * إطار إسلامي زخرفي فاخر لبدايات السور الشريفة
 */
@Composable
fun LuxurySurahHeader(
    surahName: String,
    revelationType: String = "",
    versesCount: Int = 0,
    pageNumber: Int = 0
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = EmeraldDeep,
        border = BorderStroke(1.5.dp, GoldBright),
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp, horizontal = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Text("۞", color = GoldBright, fontSize = 18.sp)
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = "سُورَةُ $surahName",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = GoldChampagne,
                    fontSize = 19.sp
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text("۞", color = GoldBright, fontSize = 18.sp)
            }

            if (revelationType.isNotBlank() || versesCount > 0) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "$revelationType • ${toArabicDigits(versesCount)} آيات • صفحة ${toArabicDigits(pageNumber)}",
                    fontSize = 11.sp,
                    color = Color.White.copy(alpha = 0.85f),
                    fontWeight = FontWeight.Medium
                )
            }
        }
    }
}

@Composable
private fun BasmalahBanner() {
    Card(
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, GoldChampagne.copy(alpha = 0.35f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "بِسْمِ اللَّهِ الرَّحْمَٰنِ الرَّحِيمِ",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = titleColor(),
                fontSize = 21.sp
            )
        }
    }
}

@Composable
private fun ModeChoiceChip(label: String, isSelected: Boolean, onClick: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = if (isSelected) (if (isDarkThemeActive()) GoldDark else EmeraldDeep) else MaterialTheme.colorScheme.surfaceVariant,
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .clickable { onClick() }
    ) {
        Text(
            text = label,
            color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}
