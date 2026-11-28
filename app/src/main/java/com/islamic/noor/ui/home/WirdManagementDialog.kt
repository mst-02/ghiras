package com.islamic.noor.ui.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.islamic.noor.R
import com.islamic.noor.data.local.WirdManager
import com.islamic.noor.data.repository.AzkarRepository
import com.islamic.noor.data.repository.QuranRepository
import com.islamic.noor.domain.model.DailyWirdItem
import com.islamic.noor.domain.model.WirdType
import com.islamic.noor.ui.theme.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WirdManagementDialog(
    wirdManager: WirdManager,
    onDismiss: () -> Unit
) {
    val wirdList by wirdManager.wirdList.collectAsState()
    val activeWirdId by wirdManager.activeWirdId.collectAsState()

    var isAddingNewWird by remember { mutableStateOf(false) }

    // حالة إضافة ورد جديد
    var selectedTab by remember { mutableIntStateOf(0) } // 0 = قرآن، 1 = أذكار
    var quranMode by remember { mutableIntStateOf(0) } // 0 = سورة وآيات، 1 = جزء

    // بيانات القرآن
    val allSurahs = QuranRepository.SURAH_LIST
    var selectedSurah by remember { mutableStateOf(allSurahs[1]) } // سورة البقرة افتراضياً
    var surahSearchQuery by remember { mutableStateOf("") }
    var showSurahDropdown by remember { mutableStateOf(false) }

    var fromAyahStr by remember { mutableStateOf("1") }
    var toAyahStr by remember { mutableStateOf("20") }
    var selectedJuzNumber by remember { mutableIntStateOf(1) }

    // بيانات الأذكار
    val azkarRepo = remember { AzkarRepository.instance }
    val customAzkar by azkarRepo.customAzkarList.collectAsState()
    val allCombinedAzkar = remember(customAzkar) {
        val base = AzkarRepository.ALL_AZKAR.map { it.category to it.text }
        val custom = customAzkar.map { it.category to it.text }
        base + custom
    }

    var selectedZekrText by remember { mutableStateOf("سُبْحَانَ اللهِ وَبِحَمْدِهِ ، سُبْحَانَ اللهِ الْعَظِيمِ") }
    var zekrCategory by remember { mutableStateOf("أذكار الصباح") }
    var zekrSearchQuery by remember { mutableStateOf("") }
    var showZekrDropdown by remember { mutableStateOf(false) }
    var zekrTargetCountStr by remember { mutableStateOf("33") }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Card(
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 8.dp),
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .fillMaxHeight(0.88f)
                .border(1.5.dp, GoldBright.copy(alpha = 0.5f), RoundedCornerShape(24.dp))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(20.dp)
            ) {
                // رأس النافذة
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            shape = CircleShape,
                            color = EmeraldDeep,
                            modifier = Modifier.size(40.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    painter = painterResource(id = R.drawable.ic_modern_note_pen),
                                    contentDescription = null,
                                    tint = GoldBright,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "إدارة وردك اليومي",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = titleColor()
                            )
                            Text(
                                text = if (isAddingNewWird) "إضافة ورد يومي جديد" else "اختر وردك النشط أو أضف ورداً جديداً",
                                fontSize = 11.sp,
                                color = GoldDark,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }

                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "إغلاق", tint = titleColor())
                    }
                }

                HorizontalDivider(
                    color = GoldChampagne.copy(alpha = 0.3f),
                    modifier = Modifier.padding(vertical = 12.dp)
                )

                if (!isAddingNewWird) {
                    // ==========================================
                    // عرض قائمة الأوراد الحالية + زر الإضافة بالأسفل
                    // ==========================================
                    LazyColumn(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(wirdList, key = { it.id }) { item ->
                            val isActive = item.id == activeWirdId

                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = if (isActive) EmeraldLight else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                                border = BorderStroke(
                                    1.2.dp,
                                    if (isActive) GoldBright else Color.Transparent
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable {
                                        wirdManager.setActiveWird(item.id)
                                    }
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Surface(
                                            shape = CircleShape,
                                            color = if (isActive) EmeraldDeep else MaterialTheme.colorScheme.surface,
                                            modifier = Modifier.size(36.dp)
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(
                                                    imageVector = if (item.type == WirdType.AZKAR) Icons.Default.Mosque else Icons.AutoMirrored.Filled.MenuBook,
                                                    contentDescription = null,
                                                    tint = if (isActive) GoldBright else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        }

                                        Spacer(modifier = Modifier.width(12.dp))

                                        Column {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Text(
                                                    text = item.title,
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 13.sp,
                                                    color = if (isActive) EmeraldDeep else MaterialTheme.colorScheme.onSurface
                                                )
                                                if (isActive) {
                                                    Spacer(modifier = Modifier.width(6.dp))
                                                    Surface(
                                                        shape = RoundedCornerShape(6.dp),
                                                        color = GoldBright
                                                    ) {
                                                        Text(
                                                            text = "النشط",
                                                            fontSize = 9.sp,
                                                            fontWeight = FontWeight.Bold,
                                                            color = EmeraldDeep,
                                                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                                                        )
                                                    }
                                                }
                                            }
                                            if (item.subtitle.isNotBlank()) {
                                                Text(
                                                    text = item.subtitle,
                                                    fontSize = 10.sp,
                                                    color = if (isActive) EmeraldDeep.copy(alpha = 0.8f) else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.55f),
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                    }

                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        if (wirdList.size > 1) {
                                            IconButton(
                                                onClick = { wirdManager.removeWird(item.id) },
                                                modifier = Modifier.size(28.dp)
                                            ) {
                                                Icon(
                                                    Icons.Default.DeleteOutline,
                                                    contentDescription = "حذف الورد",
                                                    tint = MaterialTheme.colorScheme.error.copy(alpha = 0.7f),
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        }

                                        Spacer(modifier = Modifier.width(4.dp))

                                        Icon(
                                            imageVector = if (isActive) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked,
                                            contentDescription = null,
                                            tint = if (isActive) EmeraldDeep else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.3f),
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                            }
                        }

                        // ==========================================
                        // زر إضافة ورد يومي (دائماً في أسفل القائمة كما طلب المستخدم)
                        // ==========================================
                        item {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = GoldChampagne.copy(alpha = 0.15f),
                                border = BorderStroke(1.2.dp, GoldBright.copy(alpha = 0.7f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 6.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable { isAddingNewWird = true }
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 14.dp),
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        Icons.Default.AddCircleOutline,
                                        contentDescription = null,
                                        tint = GoldBright,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "إضافة ورد يومي جديد (+)",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp,
                                        color = titleColor()
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Button(
                        onClick = onDismiss,
                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldDeep),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("تم واختيار", color = Color.White, fontWeight = FontWeight.Bold)
                    }

                } else {
                    // ==========================================
                    // واجهة إضافة ورد جديد (تبويب قرآن / أذكار)
                    // ==========================================
                    TabRow(
                        selectedTabIndex = selectedTab,
                        containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                        contentColor = GoldBright,
                        indicator = {},
                        divider = {},
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                    ) {
                        Tab(
                            selected = selectedTab == 0,
                            onClick = { selectedTab = 0 },
                            text = {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.AutoMirrored.Filled.MenuBook, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("📖 القرآن الكريم", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                }
                            },
                            selectedContentColor = EmeraldDeep,
                            unselectedContentColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (selectedTab == 0) GoldChampagne else Color.Transparent)
                        )
                        Tab(
                            selected = selectedTab == 1,
                            onClick = { selectedTab = 1 },
                            text = {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.Mosque, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("📿 الأذكار اليومية", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                }
                            },
                            selectedContentColor = EmeraldDeep,
                            unselectedContentColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (selectedTab == 1) GoldChampagne else Color.Transparent)
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    LazyColumn(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        if (selectedTab == 0) {
                            // ------------------------------------
                            // تبويب القرآن: إما سورة وآيات أو جزء كامل
                            // ------------------------------------
                            item {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    FilterChip(
                                        selected = quranMode == 0,
                                        onClick = { quranMode = 0 },
                                        label = { Text("سورة مع نطاق آيات", fontSize = 11.sp, fontWeight = FontWeight.Bold) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = EmeraldDeep,
                                            selectedLabelColor = Color.White
                                        ),
                                        modifier = Modifier.weight(1f)
                                    )
                                    FilterChip(
                                        selected = quranMode == 1,
                                        onClick = { quranMode = 1 },
                                        label = { Text("تحديد جزء كامل", fontSize = 11.sp, fontWeight = FontWeight.Bold) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = EmeraldDeep,
                                            selectedLabelColor = Color.White
                                        ),
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }

                            if (quranMode == 0) {
                                item {
                                    Text("اختر السورة الشريفة:", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = titleColor())
                                    Spacer(modifier = Modifier.height(4.dp))

                                    // حقل اختيار وبحث السورة
                                    OutlinedCard(
                                        shape = RoundedCornerShape(12.dp),
                                        colors = CardDefaults.outlinedCardColors(containerColor = MaterialTheme.colorScheme.surface),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable { showSurahDropdown = !showSurahDropdown }
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 14.dp, vertical = 12.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = "سورة ${selectedSurah.nameArabic} (${selectedSurah.versesCount} آيات)",
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 13.sp,
                                                color = EmeraldDeep
                                            )
                                            Icon(Icons.Default.ArrowDropDown, contentDescription = null, tint = GoldBright)
                                        }
                                    }

                                    if (showSurahDropdown) {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(top = 6.dp)
                                                .border(1.dp, GoldChampagne, RoundedCornerShape(10.dp))
                                                .background(MaterialTheme.colorScheme.surface)
                                                .padding(8.dp)
                                        ) {
                                            OutlinedTextField(
                                                value = surahSearchQuery,
                                                onValueChange = { surahSearchQuery = it },
                                                placeholder = { Text("ابحث عن سورة (مثال: الكهف، البقرة)...", fontSize = 11.sp) },
                                                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = GoldBright) },
                                                singleLine = true,
                                                shape = RoundedCornerShape(8.dp),
                                                modifier = Modifier.fillMaxWidth()
                                            )
                                            Spacer(modifier = Modifier.height(6.dp))

                                            val filteredSurahs = allSurahs.filter {
                                                it.nameArabic.contains(surahSearchQuery.trim()) ||
                                                "${it.id}".contains(surahSearchQuery.trim())
                                            }.take(8)

                                            filteredSurahs.forEach { s ->
                                                Surface(
                                                    shape = RoundedCornerShape(6.dp),
                                                    color = if (s.id == selectedSurah.id) EmeraldLight else Color.Transparent,
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .clickable {
                                                            selectedSurah = s
                                                            toAyahStr = s.versesCount.coerceAtMost(20).toString()
                                                            showSurahDropdown = false
                                                        }
                                                        .padding(horizontal = 8.dp, vertical = 6.dp)
                                                ) {
                                                    Text(
                                                        text = "${s.id}. سورة ${s.nameArabic} (${s.versesCount} آيات)",
                                                        fontSize = 12.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = if (s.id == selectedSurah.id) EmeraldDeep else MaterialTheme.colorScheme.onSurface
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }

                                item {
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text("نطاق الآيات للورد اليومي:", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = titleColor())
                                    Spacer(modifier = Modifier.height(6.dp))

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        OutlinedTextField(
                                            value = fromAyahStr,
                                            onValueChange = { fromAyahStr = it.filter { ch -> ch.isDigit() } },
                                            label = { Text("من الآية", fontSize = 11.sp) },
                                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                            shape = RoundedCornerShape(10.dp),
                                            modifier = Modifier.weight(1f)
                                        )
                                        OutlinedTextField(
                                            value = toAyahStr,
                                            onValueChange = { toAyahStr = it.filter { ch -> ch.isDigit() } },
                                            label = { Text("إلى الآية", fontSize = 11.sp) },
                                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                            shape = RoundedCornerShape(10.dp),
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }
                            } else {
                                // اختيار جزء من الأجزاء الثلاثين
                                item {
                                    Text("اختر الجزء المبارك (١ إلى ٣٠):", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = titleColor())
                                    Spacer(modifier = Modifier.height(6.dp))

                                    val juzNames = listOf(
                                        "الجزء الأول (الم - البقرة ١)",
                                        "الجزء الثاني (سيقول السفهاء - البقرة ١٤٢)",
                                        "الجزء الثالث (تلك الرسل - البقرة ٢٥٣)",
                                        "الجزء الرابع (لن تنالوا البر - آل عمران ٩٣)",
                                        "الجزء الخامس (والمحصنات - النساء ٢٤)",
                                        "الجزء السادس (لا يحب الله الجهر - النساء ١٤٨)",
                                        "الجزء السابع (وإذا سمعوا - المائدة ٨٢)",
                                        "الجزء الثامن (ولو أننا نزلنا - الأنعام ١١١)",
                                        "الجزء التاسع (قال الملأ - الأعراف ٨٨)",
                                        "الجزء العاشر (واعلموا أنما غنمتم - الأنفال ٤١)",
                                        "الجزء الحادي عشر (يعتذرون إليكم - التوبة ٩٣)",
                                        "الجزء الثاني عشر (وما من دابة - هود ٦)",
                                        "الجزء الثالث عشر (وما أبرئ نفسي - يوسف ٥٣)",
                                        "الجزء الرابع عشر (ربما يود - الحجر ٢)",
                                        "الجزء الخامس عشر (سبحان الذي أسرى - الإسراء ١)",
                                        "الجزء السادس عشر (قال ألم أقل لك - الكهف ٧٥)",
                                        "الجزء السابع عشر (اقترب للناس - الأنبياء ١)",
                                        "الجزء الثامن عشر (قد أفلح المؤمنون - المؤمنون ١)",
                                        "الجزء التاسع عشر (وقال الذين لا يرجون - الفرقان ٢١)",
                                        "الجزء العشرون (فما كان جواب قومه - النمل ٥٦)",
                                        "الجزء الحادي والعشرون (ولا تجادلوا - العنكبوت ٤٦)",
                                        "الجزء الثاني والعشرون (ومن يقنت - الأحزاب ٣١)",
                                        "الجزء الثالث والعشرون (وما أنزلنا - يس ٢٨)",
                                        "الجزء الرابع والعشرون (فمن أظلم - الزمر ٣٢)",
                                        "الجزء الخامس والعشرون (إليه يرد علم الساعة - فصلت ٤٧)",
                                        "الجزء السادس والعشرون (حم - الأحقاف ١)",
                                        "الجزء السابع والعشرون (قال فما خطبكم - الذاريات ٣١)",
                                        "الجزء الثامن والعشرون (قد سمع الله - المجادلة ١)",
                                        "الجزء التاسع والعشرون (تبارك الذي - الملك ١)",
                                        "الجزء الثلاثون (عمّ يتساءلون - النبأ ١)"
                                    )

                                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        juzNames.forEachIndexed { idx, name ->
                                            val jNum = idx + 1
                                            Surface(
                                                shape = RoundedCornerShape(8.dp),
                                                color = if (selectedJuzNumber == jNum) EmeraldLight else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f),
                                                border = BorderStroke(1.dp, if (selectedJuzNumber == jNum) GoldBright else Color.Transparent),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clickable { selectedJuzNumber = jNum }
                                                    .padding(horizontal = 4.dp, vertical = 2.dp)
                                            ) {
                                                Row(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .padding(horizontal = 12.dp, vertical = 8.dp),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Text(
                                                        text = name,
                                                        fontSize = 12.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = if (selectedJuzNumber == jNum) EmeraldDeep else MaterialTheme.colorScheme.onSurface
                                                    )
                                                    if (selectedJuzNumber == jNum) {
                                                        Icon(Icons.Default.CheckCircle, contentDescription = null, tint = EmeraldDeep, modifier = Modifier.size(16.dp))
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        } else {
                            // ------------------------------------
                            // تبويب الأذكار اليومية
                            // ------------------------------------
                            item {
                                Text("اختر أو ابحث عن الذكر المبارك:", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = titleColor())
                                Spacer(modifier = Modifier.height(6.dp))

                                OutlinedTextField(
                                    value = zekrSearchQuery,
                                    onValueChange = {
                                        zekrSearchQuery = it
                                        showZekrDropdown = true
                                    },
                                    placeholder = { Text("ابحث في الأذكار أو اكتب ذكراً خاصاً...", fontSize = 11.sp) },
                                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = GoldBright) },
                                    trailingIcon = {
                                        IconButton(onClick = { showZekrDropdown = !showZekrDropdown }) {
                                            Icon(Icons.Default.ArrowDropDown, contentDescription = null)
                                        }
                                    },
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.fillMaxWidth()
                                )

                                val filteredAzkar = allCombinedAzkar.filter {
                                    it.second.contains(zekrSearchQuery.trim()) ||
                                    it.first.contains(zekrSearchQuery.trim())
                                }.take(6)

                                if (showZekrDropdown && filteredAzkar.isNotEmpty()) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(top = 4.dp)
                                            .border(1.dp, GoldChampagne, RoundedCornerShape(10.dp))
                                            .background(MaterialTheme.colorScheme.surface)
                                            .padding(6.dp)
                                    ) {
                                        filteredAzkar.forEach { (cat, text) ->
                                            Surface(
                                                shape = RoundedCornerShape(6.dp),
                                                color = if (text == selectedZekrText) EmeraldLight else Color.Transparent,
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clickable {
                                                        selectedZekrText = text
                                                        zekrCategory = cat
                                                        showZekrDropdown = false
                                                    }
                                                    .padding(horizontal = 8.dp, vertical = 6.dp)
                                            ) {
                                                Column {
                                                    Text(
                                                        text = text,
                                                        fontSize = 11.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        maxLines = 2,
                                                        overflow = TextOverflow.Ellipsis,
                                                        color = if (text == selectedZekrText) EmeraldDeep else MaterialTheme.colorScheme.onSurface
                                                    )
                                                    Text(
                                                        text = "• $cat",
                                                        fontSize = 9.sp,
                                                        color = GoldDark
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            item {
                                Spacer(modifier = Modifier.height(4.dp))
                                Text("الذكر المختار للورد:", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = GoldDark)
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = EmeraldLight.copy(alpha = 0.5f),
                                    border = BorderStroke(1.dp, GoldChampagne),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = selectedZekrText,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = EmeraldDeep,
                                        lineHeight = 18.sp,
                                        modifier = Modifier.padding(10.dp)
                                    )
                                }
                            }

                            item {
                                Spacer(modifier = Modifier.height(4.dp))
                                Text("عدد التكرار المستهدف في اليوم:", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = titleColor())
                                Spacer(modifier = Modifier.height(6.dp))

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    OutlinedTextField(
                                        value = zekrTargetCountStr,
                                        onValueChange = { zekrTargetCountStr = it.filter { ch -> ch.isDigit() } },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier.weight(1f)
                                    )

                                    // Quick count chips
                                    listOf(33, 100, 300).forEach { cnt ->
                                        FilledTonalButton(
                                            onClick = { zekrTargetCountStr = cnt.toString() },
                                            shape = RoundedCornerShape(8.dp),
                                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                                        ) {
                                            Text("$cnt", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // أزرار الحفظ والإلغاء
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = { isAddingNewWird = false },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("رجوع للقائمة", color = titleColor())
                        }

                        Button(
                            onClick = {
                                if (selectedTab == 0) {
                                    if (quranMode == 0) {
                                        val sAyah = fromAyahStr.toIntOrNull()?.coerceAtLeast(1) ?: 1
                                        val eAyah = toAyahStr.toIntOrNull()?.coerceAtMost(selectedSurah.versesCount)?.coerceAtLeast(sAyah) ?: selectedSurah.versesCount
                                        val item = DailyWirdItem(
                                            type = WirdType.QURAN_SURAH,
                                            title = "سورة ${selectedSurah.nameArabic} (الآيات $sAyah - $eAyah)",
                                            subtitle = "تلاوة وتدبر في الآيات الكريمة",
                                            surahId = selectedSurah.id,
                                            surahName = selectedSurah.nameArabic,
                                            startAyah = sAyah,
                                            endAyah = eAyah
                                        )
                                        wirdManager.addWird(item)
                                    } else {
                                        val item = DailyWirdItem(
                                            type = WirdType.QURAN_JUZ,
                                            title = "الجزء $selectedJuzNumber من القرآن الكريم",
                                            subtitle = "ختمة وتلاوة جزء كامل",
                                            juzNumber = selectedJuzNumber,
                                            surahId = 1
                                        )
                                        wirdManager.addWird(item)
                                    }
                                } else {
                                    val count = zekrTargetCountStr.toIntOrNull()?.coerceAtLeast(1) ?: 33
                                    val item = DailyWirdItem(
                                        type = WirdType.AZKAR,
                                        title = "$zekrCategory ($count مرة)",
                                        subtitle = selectedZekrText.take(45) + "...",
                                        zekrCategory = zekrCategory,
                                        zekrText = selectedZekrText,
                                        targetCount = count
                                    )
                                    wirdManager.addWird(item)
                                }
                                isAddingNewWird = false
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = EmeraldDeep),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1.3f)
                        ) {
                            Icon(Icons.Default.Save, contentDescription = null, tint = GoldBright, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("حفظ الورد", color = Color.White, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}
