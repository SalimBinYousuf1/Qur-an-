package com.example.feature.hub

import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.components.CardSection
import com.example.ui.components.QuranSnackbarHost
import com.example.ui.components.StandardTopBar
import com.example.ui.components.TactileHapticOnPress
import com.example.ui.components.appBackdropBrush
import com.example.ui.components.tactile3DPress
import com.example.ui.theme.AmiriFamily
import com.example.ui.theme.LocalQuranColors
import com.example.ui.theme.QuranDimens
import com.example.ui.theme.QuranTypographyTokens
import kotlinx.coroutines.launch

data class DailyDua(
    val id: String,
    val category: String,
    val title: String,
    val arabic: String,
    val transliteration: String,
    val english: String,
    val urdu: String,
    val reference: String,
    val recommendedCount: Int = 1
)

object DailyDuasData {
    val categories = listOf(
        "All", "Morning", "Evening", "Sleep", "Ruqyah & Healing",
        "Anxiety", "Forgiveness", "Parents", "Travel", "Meals"
    )

    val duas: List<DailyDua> = listOf(
        DailyDua(
            id = "morning_gratitude",
            category = "Morning",
            title = "Upon Waking Up",
            arabic = "الْحَمْدُ لِلَّهِ الَّذِي أَحْيَانَا بَعْدَ مَا أَمَاتَنَا وَإِلَيْهِ النُّشُورُ",
            transliteration = "Alhamdulillahil-ladhi ahyana ba'da ma amatana wa ilayhin-nushur",
            english = "All praise is for Allah who gave us life after having taken it from us and unto Him is the resurrection.",
            urdu = "تمام تعریفیں اس اللہ کے لیے ہیں جس نے ہمیں موت (نیند) کے بعد زندگی عطا کی اور اسی کی طرف لوٹ کر جانا ہے۔",
            reference = "Sahih al-Bukhari"
        ),
        DailyDua(
            id = "morning_protection",
            category = "Morning",
            title = "Morning Protection",
            arabic = "بِسْمِ اللَّهِ الَّذِي لَا يَضُرُّ مَعَ اسْمِهِ شَيْءٌ فِي الْأَرْضِ وَلَا فِي السَّمَاءِ وَهُوَ السَّمِيعُ الْعَلِيمُ",
            transliteration = "Bismillahil-ladhi la yadurru ma'asmihi shay'un fil-ardi wa la fis-sama'i wa huwas-Sami'ul-'Alim",
            english = "In the name of Allah, with whose name nothing on earth or in heaven can cause harm, and He is the All-Hearing, All-Knowing.",
            urdu = "اللہ کے نام کے ساتھ جس کے نام کی برکت سے زمین اور آسمان میں کوئی چیز نقصان نہیں پہنچا سکتی اور وہ خوب سننے والا، جاننے والا ہے۔",
            reference = "Sunan Abi Dawud (3x morning & evening)",
            recommendedCount = 3
        ),
        DailyDua(
            id = "evening_contentment",
            category = "Evening",
            title = "Contentment with Islam",
            arabic = "رَضِيتُ بِاللَّهِ رَبًّا، وَبِالْإِسْلَامِ دِينًا، وَبِمُحَمَّدٍ صَلَّى اللَّهُ عَلَيْهِ وَسَلَّمَ نَبِيًّا",
            transliteration = "Raditu billahi Rabba, wa bil-Islami dina, wa bi-Muhammadin (sallallahu 'alayhi wa sallam) nabiyya",
            english = "I am pleased with Allah as my Lord, Islam as my religion, and Muhammad ﷺ as my Prophet.",
            urdu = "میں اللہ کے رب ہونے پر، اسلام کے دین ہونے پر اور محمد ﷺ کے نبی ہونے پر راضی ہوں۔",
            reference = "Musnad Ahmad (3x)",
            recommendedCount = 3
        ),
        DailyDua(
            id = "evening_shelter",
            category = "Evening",
            title = "Seeking Refuge in Allah's Words",
            arabic = "أَعُوذُ بِكَلِمَاتِ اللَّهِ التَّامَّاتِ مِنْ شَرِّ مَا خَلَقَ",
            transliteration = "A'udhu bikalimatillahit-tammati min sharri ma khalaq",
            english = "I seek refuge in the perfect words of Allah from the evil of what He has created.",
            urdu = "میں اللہ کے کامل کلمات کی پناہ مانگتا ہوں ہر اس چیز کے شر سے جو اس نے پیدا کی ہے۔",
            reference = "Sahih Muslim (3x)",
            recommendedCount = 3
        ),
        DailyDua(
            id = "sleep_bismika",
            category = "Sleep",
            title = "Before Going to Sleep",
            arabic = "بِاسْمِكَ اللَّهُمَّ أَمُوتُ وَأَحْيَا",
            transliteration = "Bismika Allahumma amutu wa ahya",
            english = "In Your name, O Allah, I die (sleep) and I live.",
            urdu = "اے اللہ! تیرے ہی نام کے ساتھ میں مرتا ہوں (سوتا ہوں) اور جیتا ہوں۔",
            reference = "Sahih al-Bukhari"
        ),
        DailyDua(
            id = "ruqyah_shifa",
            category = "Ruqyah & Healing",
            title = "Ruqyah for Complete Healing",
            arabic = "اللَّهُمَّ رَبَّ النَّاسِ أَذْهِبِ الْبَاسَ، اشْفِهِ وَأَنْتَ الشَّافِي، لَا شِفَاءَ إِلَّا شِفَاؤُكَ، شِفَاءً لَا يُغَادِرُ سَقَمًا",
            transliteration = "Allahumma Rabban-nas, adhhibil-ba'sa, ishfi wa Antash-Shafi, la shifa'a illa shifa'uka, shifa'an la yughadiru saqama",
            english = "O Allah, Lord of mankind, remove the illness. Cure, for You are the Healer. There is no cure except Your cure, a cure that leaves behind no ailment.",
            urdu = "اے اللہ! لوگوں کے رب، تکلیف دور فرما، شفا عطا کر تو ہی شفا دینے والا ہے، تیری شفا کے سوا کوئی شفا نہیں، ایسی شفا جو کسی بیماری کو باقی نہ چھوڑے۔",
            reference = "Sahih al-Bukhari & Muslim"
        ),
        DailyDua(
            id = "ruqyah_pain",
            category = "Ruqyah & Healing",
            title = "Hand Over Pain (Ruqyah)",
            arabic = "أَعُوذُ بِاللَّهِ وَقُدْرَتِهِ مِنْ شَرِّ مَا أَجِدُ وَأُحَاذِرُ",
            transliteration = "A'udhu billahi wa qudratihi min sharri ma ajidu wa uhadhir",
            english = "I seek refuge in Allah and His power from the evil of what I feel and guard against.",
            urdu = "میں اللہ اور اس کی قدرت کی پناہ مانگتا ہوں اس شر سے جو میں محسوس کرتا ہوں اور جس سے ڈرتا ہوں۔",
            reference = "Sahih Muslim (Say Bismillah 3x, then this 7x)",
            recommendedCount = 7
        ),
        DailyDua(
            id = "anxiety_relief",
            category = "Anxiety",
            title = "Ease from Distress & Worry",
            arabic = "اللَّهُمَّ إِنِّي أَعُوذُ بِكَ مِنَ الْهَمِّ وَالْحَزَنِ، وَالْعَجْزِ وَالْكَسَلِ، وَالْبُخْلِ وَالْجُبْنِ، وَضَلَعِ الدَّيْنِ وَغَلَبَةِ الرِّجَالِ",
            transliteration = "Allahumma inni a'udhu bika minal-hammi wal-hazan, wal-'ajzi wal-kasal, wal-bukhli wal-jubn, wa dala'id-dayni wa ghalabatir-rijal",
            english = "O Allah, I seek refuge in You from anxiety and sorrow, weakness and laziness, miserliness and cowardice, the burden of debt, and being overpowered by people.",
            urdu = "اے اللہ! میں تیری پناہ مانگتا ہوں فکر و غم، عاجزی اور سستی، بخل اور بزدلی، قرض کے بوجھ اور لوگوں کے غلبے سے۔",
            reference = "Sahih al-Bukhari"
        ),
        DailyDua(
            id = "anxiety_yunus",
            category = "Anxiety",
            title = "Dua of Prophet Yunus (AS)",
            arabic = "لَا إِلَٰهَ إِلَّا أَنْتَ سُبْحَانَكَ إِنِّي كُنْتُ مِنَ الظَّالِمِينَ",
            transliteration = "La ilaha illa Anta Subhanaka inni kuntu minaz-zalimin",
            english = "There is no deity except You; exalted are You. Indeed, I have been of the wrongdoers.",
            urdu = "تیرے سوا کوئی معبود نہیں، تو پاک ہے، بے شک میں ظالموں میں سے ہوں۔",
            reference = "Surah Al-Anbiya 21:87",
            recommendedCount = 3
        ),
        DailyDua(
            id = "sayyidul_istighfar",
            category = "Forgiveness",
            title = "Sayyid al-Istighfar",
            arabic = "اللَّهُمَّ أَنْتَ رَبِّي لَا إِلَٰهَ إِلَّا أَنْتَ، خَلَقْتَنِي وَأَنَا عَبْدُكَ، وَأَنَا عَلَى عَهْدِكَ وَوَعْدِكَ مَا اسْتَطَعْتُ، أَعُوذُ بِكَ مِنْ شَرِّ مَا صَنَعْتُ، أَبُوءُ لَكَ بِنِعْمَتِكَ عَلَيَّ وَأَبُوءُ بِذَنْبِي فَاغْفِرْ لِي فَإِنَّهُ لَا يَغْفِرُ الذُّنُوبَ إِلَّا أَنْتَ",
            transliteration = "Allahumma Anta Rabbi la ilaha illa Anta, khalaqtani wa ana 'abduka, wa ana 'ala 'ahdika wa wa'dika mastata'tu, a'udhu bika min sharri ma sana'tu, abu'u laka bini'matika 'alayya wa abu'u bidhanbi faghfir li fa innahu la yaghfirudh-dhunuba illa Anta",
            english = "O Allah, You are my Lord; none has the right to be worshipped except You. You created me and I am Your servant, and I abide to Your covenant and promise as best I can. I seek refuge in You from the evil of what I have done. I acknowledge Your favor upon me and acknowledge my sin, so forgive me, for none forgives sins except You.",
            urdu = "اے اللہ! تو میرا رب ہے، تیرے سوا کوئی معبود نہیں، تو نے مجھے پیدا کیا اور میں تیرا بندہ ہوں... پس مجھے بخش دے کیونکہ تیرے سوا گناہوں کو کوئی معاف نہیں کرتا۔",
            reference = "Sahih al-Bukhari"
        ),
        DailyDua(
            id = "parents_mercy",
            category = "Parents",
            title = "Mercy for Parents",
            arabic = "رَّبِّ ارْحَمْهُمَا كَمَا رَبَّيَانِي صَغِيرًا",
            transliteration = "Rabbir-hamhuma kama rabbayani saghira",
            english = "My Lord, have mercy upon them both as they brought me up when I was small.",
            urdu = "اے میرے رب! ان دونوں پر رحم فرما جیسا کہ انہوں نے بچپن میں میری پرورش کی۔",
            reference = "Surah Al-Isra 17:24"
        ),
        DailyDua(
            id = "travel_safar",
            category = "Travel",
            title = "Dua for Journey / Travel",
            arabic = "سُبْحَانَ الَّذِي سَخَّرَ لَنَا هَٰذَا وَمَا كُنَّا لَهُ مُقْرِنِينَ وَإِنَّا إِلَىٰ رَبِّنَا لَمُنقَلِبُونَ",
            transliteration = "Subhanal-ladhi sakhkhara lana hadha wa ma kunna lahu muqrinin, wa inna ila Rabbina lamunqalibun",
            english = "Glory to Him who has subjected this to us, and we could never have subdued it ourselves; surely to our Lord we will return.",
            urdu = "پاک ہے وہ ذات جس نے اسے ہمارے تابع کر دیا حالانکہ ہم اسے قابو میں لانے والے نہ تھے اور یقیناً ہمیں اپنے رب کی طرف لوٹنا ہے۔",
            reference = "Surah Az-Zukhruf 43:13–14"
        ),
        DailyDua(
            id = "meal_before",
            category = "Meals",
            title = "Before Eating",
            arabic = "بِسْمِ اللَّهِ وَعَلَى بَرَكَةِ اللَّهِ",
            transliteration = "Bismillahi wa 'ala barakatillah",
            english = "In the name of Allah and with the blessings of Allah.",
            urdu = "اللہ کے نام کے ساتھ اور اللہ کی برکت پر۔",
            reference = "Hisnul Muslim"
        ),
        DailyDua(
            id = "meal_after",
            category = "Meals",
            title = "After Finishing a Meal",
            arabic = "الْحَمْدُ لِلَّهِ الَّذِي أَطْعَمَنَا وَسَقَانَا وَجَعَلَنَا مُسْلِمِينَ",
            transliteration = "Alhamdulillahil-ladhi at'amana wa saqana wa ja'alana Muslimin",
            english = "All praise is for Allah who fed us, gave us drink, and made us Muslims.",
            urdu = "تمام تعریفیں اللہ کے لیے ہیں جس نے ہمیں کھلایا اور پلایا اور ہمیں مسلمان بنایا۔",
            reference = "Sunan Abi Dawud"
        )
    )
}

@Composable
fun DailyDuasScreen(onBack: () -> Unit) {
    val colors = LocalQuranColors.current
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    var selectedCategory by remember { mutableStateOf("All") }
    val counts = remember { mutableStateMapOf<String, Int>() }

    val filtered = remember(selectedCategory) {
        if (selectedCategory == "All") DailyDuasData.duas
        else DailyDuasData.duas.filter { it.category == selectedCategory }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(appBackdropBrush())
    ) {
        Scaffold(
            containerColor = Color.Transparent,
            snackbarHost = { QuranSnackbarHost(snackbarHostState) },
            topBar = {
                StandardTopBar(title = "Daily Duas & Ruqyah", onBack = onBack)
            },
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
                .testTag("daily_duas_screen")
        ) { padding ->
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 760.dp)
                        .padding(padding),
                    contentPadding = PaddingValues(
                        horizontal = QuranDimens.ScreenHorizontalPadding,
                        vertical = 12.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(DailyDuasData.categories) { cat ->
                                FilterChip(
                                    selected = selectedCategory == cat,
                                    onClick = { selectedCategory = cat },
                                    label = { Text(cat) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = colors.primary,
                                        selectedLabelColor = Color.White,
                                        containerColor = colors.surface,
                                        labelColor = colors.textPrimary
                                    ),
                                    border = FilterChipDefaults.filterChipBorder(
                                        enabled = true,
                                        selected = selectedCategory == cat,
                                        borderColor = colors.divider,
                                        selectedBorderColor = colors.primary
                                    ),
                                    modifier = Modifier.height(48.dp)
                                )
                            }
                        }
                    }

                    items(filtered, key = { it.id }) { dua ->
                        val count = counts[dua.id] ?: 0
                        val countInteraction = remember { MutableInteractionSource() }
                        val countPressed by countInteraction.collectIsPressedAsState()
                        TactileHapticOnPress(countInteraction)

                        CardSection {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = dua.title,
                                            style = QuranTypographyTokens.SectionTitle,
                                            color = colors.textPrimary
                                        )
                                        Text(
                                            text = "${dua.category} • ${dua.reference}",
                                            style = QuranTypographyTokens.Caption,
                                            color = colors.primary
                                        )
                                    }
                                    Row {
                                        IconButton(
                                            onClick = {
                                                val txt = "${dua.title}\n\n${dua.arabic}\n\n${dua.transliteration}\n\n${dua.english}\n\n${dua.urdu}\n(${dua.reference})"
                                                clipboard.setText(AnnotatedString(txt))
                                                scope.launch { snackbarHostState.showSnackbar("Dua copied") }
                                            },
                                            modifier = Modifier.size(48.dp)
                                        ) {
                                            Icon(Icons.Outlined.ContentCopy, contentDescription = "Copy dua", tint = colors.textSecondary)
                                        }
                                        IconButton(
                                            onClick = {
                                                val txt = "${dua.title}\n\n${dua.arabic}\n\n${dua.english}\n(${dua.reference})"
                                                runCatching {
                                                    context.startActivity(
                                                        Intent.createChooser(
                                                            Intent(Intent.ACTION_SEND).apply {
                                                                type = "text/plain"
                                                                putExtra(Intent.EXTRA_TEXT, txt)
                                                            },
                                                            "Share Dua"
                                                        )
                                                    )
                                                }
                                            },
                                            modifier = Modifier.size(48.dp)
                                        ) {
                                            Icon(Icons.Outlined.Share, contentDescription = "Share dua", tint = colors.textSecondary)
                                        }
                                    }
                                }

                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = colors.primarySoft,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = dua.arabic,
                                        fontFamily = AmiriFamily,
                                        fontSize = 23.sp,
                                        lineHeight = 40.sp,
                                        color = colors.textPrimary,
                                        textAlign = TextAlign.End,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 14.dp, vertical = 12.dp)
                                    )
                                }

                                Text(
                                    text = dua.transliteration,
                                    style = QuranTypographyTokens.Caption.copy(fontWeight = FontWeight.Medium),
                                    color = colors.textSecondary
                                )
                                Text(
                                    text = dua.english,
                                    style = QuranTypographyTokens.Body,
                                    color = colors.textPrimary
                                )
                                Text(
                                    text = dua.urdu,
                                    style = QuranTypographyTokens.Body.copy(fontSize = 15.sp),
                                    color = colors.textSecondary,
                                    textAlign = TextAlign.End,
                                    modifier = Modifier.fillMaxWidth()
                                )

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    OutlinedButton(
                                        onClick = { counts[dua.id] = count + 1 },
                                        interactionSource = countInteraction,
                                        border = BorderStroke(1.dp, if (count >= dua.recommendedCount) colors.primary else colors.divider),
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier
                                            .height(48.dp)
                                            .tactile3DPress(countPressed)
                                    ) {
                                        Text(
                                            text = "Recited: $count / ${dua.recommendedCount}",
                                            style = QuranTypographyTokens.Caption.copy(fontWeight = FontWeight.SemiBold),
                                            color = if (count >= dua.recommendedCount) colors.primary else colors.textPrimary
                                        )
                                    }
                                    if (count > 0) {
                                        Spacer(modifier = Modifier.width(8.dp))
                                        OutlinedButton(
                                            onClick = { counts[dua.id] = 0 },
                                            border = BorderStroke(1.dp, colors.divider),
                                            shape = RoundedCornerShape(12.dp),
                                            modifier = Modifier.height(48.dp)
                                        ) {
                                            Text("Reset", style = QuranTypographyTokens.Caption, color = colors.textSecondary)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    item { Spacer(modifier = Modifier.height(16.dp)) }
                }
            }
        }
    }
}
