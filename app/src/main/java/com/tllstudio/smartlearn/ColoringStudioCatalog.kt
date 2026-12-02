package com.tllstudio.smartlearn

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.compose.ui.graphics.Color
import java.io.File
import java.io.FileOutputStream

enum class ColoringStudioMode(
    val id: String,
    val title: String,
    val subtitle: String,
    val badge: String,
    val emoji: String,
    val accentColor: Color,
    val cardBgColor: Color,
    val borderColor: Color
) {
    COLORING_BOOK(
        id = "COLORING_BOOK",
        title = "Coloring Book",
        subtitle = "24 drawings • Fill, Crayon & Brush",
        badge = "6 Packs",
        emoji = "🎨",
        accentColor = Color(0xFFEA580C),
        cardBgColor = Color(0xFFFFF7ED),
        borderColor = Color(0xFFFDBA74)
    ),
    NEON_GLOW(
        id = "NEON_GLOW",
        title = "Neon Glow",
        subtitle = "Glowing pencils & Kaleidoscope",
        badge = "Glow",
        emoji = "✨",
        accentColor = Color(0xFF9333EA),
        cardBgColor = Color(0xFF1E1B4B),
        borderColor = Color(0xFFA855F7)
    ),
    PIXEL_ART(
        id = "PIXEL_ART",
        title = "Pixel Art",
        subtitle = "10 cute pixel grids + Free Grid",
        badge = "Grid",
        emoji = "🧩",
        accentColor = Color(0xFFE11D48),
        cardBgColor = Color(0xFFFFF1F2),
        borderColor = Color(0xFFFDA4AF)
    ),
    SAND_DRAW(
        id = "SAND_DRAW",
        title = "Beach Sand",
        subtitle = "Draw in sand & wash with waves",
        badge = "Relax",
        emoji = "🏖️",
        accentColor = Color(0xFFD97706),
        cardBgColor = Color(0xFFFFFBEB),
        borderColor = Color(0xFFFCD34D)
    ),
    MANDALA_ART(
        id = "MANDALA_ART",
        title = "Mandala Art",
        subtitle = "6 tap-to-fill floral mandalas",
        badge = "Focus",
        emoji = "🌸",
        accentColor = Color(0xFF0D9488),
        cardBgColor = Color(0xFFF0FDFA),
        borderColor = Color(0xFF5EEAD4)
    ),
    GLITTER_TRACING(
        id = "GLITTER_TRACING",
        title = "Glitter Tracing",
        subtitle = "Trace 0–10 & A–Z with sparkles",
        badge = "Learn",
        emoji = "✏️",
        accentColor = Color(0xFFDB2777),
        cardBgColor = Color(0xFFFDF2F8),
        borderColor = Color(0xFFF9A8D4)
    ),
    MUSIC_ISLAND(
        id = "MUSIC_ISLAND",
        title = "Music Island",
        subtitle = "Starfish, Piano & Drum Kit",
        badge = "3 Instruments",
        emoji = "🎵",
        accentColor = Color(0xFF0284C7),
        cardBgColor = Color(0xFFF0F9FF),
        borderColor = Color(0xFF7DD3FC)
    ),
    CREATIVE_GAMES(
        id = "CREATIVE_GAMES",
        title = "Math & Memory",
        subtitle = "Visual math & picture memory",
        badge = "Brain",
        emoji = "🧠",
        accentColor = Color(0xFF16A34A),
        cardBgColor = Color(0xFFF0FDF4),
        borderColor = Color(0xFF86EFAC)
    )
}

enum class ArtBrushTool(val label: String, val emoji: String) {
    BUCKET("Fill", "🪣"),
    CRAYON("Crayon", "🖍️"),
    PENCIL("Pencil", "✏️"),
    BRUSH("Brush", "🖌️"),
    MAGIC_GLITTER("Magic", "✨"),
    ERASER("Eraser", "🧽")
}

data class ColoringPageItem(
    val id: String,
    val collectionId: String,
    val assetPath: String, // Empty string means Blank Free-Draw Notebook
    val englishName: String,
    val translations: Map<String, String>
) {
    fun getLocalizedSubtitle(langCode: String): String {
        if (langCode == "en") return ""
        return translations[langCode].orEmpty()
    }

    fun getBilingualHeader(langCode: String): String {
        val native = getLocalizedSubtitle(langCode)
        return if (native.isBlank()) englishName else "$englishName  •  $native"
    }
}

data class ColoringCollectionPack(
    val id: String,
    val title: String,
    val emoji: String,
    val coverColor: Color,
    val secondaryColor: Color,
    val previewAssetPath: String
)

data class StickerStampItem(
    val id: String,
    val pack: String,
    val emoji: String,
    val label: String,
    val tintHex: Long
)

data class PixelArtTemplate(
    val id: String,
    val title: String,
    val emoji: String,
    val gridSize: Int,
    val palette: List<Color>,
    // 0 = empty/white, 1..N = index into palette (1-based)
    val rows: List<String>
)

data class TracingCharacterSpec(
    val symbol: String,
    val spokenName: String,
    val isNumber: Boolean,
    val strokes: List<List<Pair<Float, Float>>>
)

data class SavedArtworkEntry(
    val file: File,
    val title: String,
    val timestampMs: Long
)

object ColoringStudioCatalog {

    val collections: List<ColoringCollectionPack> = listOf(
        ColoringCollectionPack(
            id = "animals",
            title = "Animals",
            emoji = "🐾",
            coverColor = Color(0xFFEC4899),
            secondaryColor = Color(0xFFFCE7F3),
            previewAssetPath = "coloring/col_animal_cat.webp"
        ),
        ColoringCollectionPack(
            id = "vehicles",
            title = "Vehicles",
            emoji = "🚗",
            coverColor = Color(0xFF2563EB),
            secondaryColor = Color(0xFFDBEAFE),
            previewAssetPath = "coloring/col_vehicle_car.webp"
        ),
        ColoringCollectionPack(
            id = "dinosaurs",
            title = "Dinosaurs",
            emoji = "🦕",
            coverColor = Color(0xFF16A34A),
            secondaryColor = Color(0xFFDCFCE7),
            previewAssetPath = "coloring/col_dino_trex.webp"
        ),
        ColoringCollectionPack(
            id = "space",
            title = "Space",
            emoji = "🚀",
            coverColor = Color(0xFF7C3AED),
            secondaryColor = Color(0xFFEDE9FE),
            previewAssetPath = "coloring/col_space_rocket.webp"
        ),
        ColoringCollectionPack(
            id = "food",
            title = "Food & Fruits",
            emoji = "🧁",
            coverColor = Color(0xFFEA580C),
            secondaryColor = Color(0xFFFFEDD5),
            previewAssetPath = "coloring/col_food_cupcake.webp"
        ),
        ColoringCollectionPack(
            id = "nature",
            title = "Nature & Sea",
            emoji = "🦋",
            coverColor = Color(0xFF0D9488),
            secondaryColor = Color(0xFFCCFBF1),
            previewAssetPath = "coloring/col_nature_butterfly.webp"
        ),
        ColoringCollectionPack(
            id = "freedraw",
            title = "Free Draw",
            emoji = "📓",
            coverColor = Color(0xFFD97706),
            secondaryColor = Color(0xFFFEF3C7),
            previewAssetPath = ""
        )
    )

    val pages: List<ColoringPageItem> = listOf(
        // Animals
        ColoringPageItem(
            id = "animal_cat", collectionId = "animals", assetPath = "coloring/col_animal_cat.webp",
            englishName = "Cat",
            translations = mapOf(
                "en_ur" to "بلی", "en_hi" to "बिल्ली", "en_ar" to "قطة", "en_es" to "Gato",
                "en_pt" to "Gato", "en_bn" to "বিড়াল", "en_ta" to "பூனை", "en_te" to "పిల్లి",
                "en_mr" to "मांजर", "en_gu" to "બિલાડી"
            )
        ),
        ColoringPageItem(
            id = "animal_dog", collectionId = "animals", assetPath = "coloring/col_animal_dog.webp",
            englishName = "Puppy",
            translations = mapOf(
                "en_ur" to "کتے کا بچہ", "en_hi" to "पिल्ला", "en_ar" to "جرو", "en_es" to "Perro",
                "en_pt" to "Cachorro", "en_bn" to "কুকুরছানা", "en_ta" to "நாய்க்குட்டி", "en_te" to "కుక్కపిల్ల",
                "en_mr" to "कुत्र्याचे पिल्लू", "en_gu" to "ગલુડિયું"
            )
        ),
        ColoringPageItem(
            id = "animal_lion", collectionId = "animals", assetPath = "coloring/col_animal_lion.webp",
            englishName = "Lion",
            translations = mapOf(
                "en_ur" to "شیر", "en_hi" to "शेर", "en_ar" to "أسد", "en_es" to "León",
                "en_pt" to "Leão", "en_bn" to "সিংহ", "en_ta" to "சிங்கம்", "en_te" to "సింహం",
                "en_mr" to "सिंह", "en_gu" to "સિંહ"
            )
        ),
        ColoringPageItem(
            id = "animal_elephant", collectionId = "animals", assetPath = "coloring/col_animal_elephant.webp",
            englishName = "Elephant",
            translations = mapOf(
                "en_ur" to "ہاتھی", "en_hi" to "हाथी", "en_ar" to "فيل", "en_es" to "Elefante",
                "en_pt" to "Elefante", "en_bn" to "হাতি", "en_ta" to "யானை", "en_te" to "ఏనుగు",
                "en_mr" to "हत्ती", "en_gu" to "હાથી"
            )
        ),
        // Vehicles
        ColoringPageItem(
            id = "vehicle_car", collectionId = "vehicles", assetPath = "coloring/col_vehicle_car.webp",
            englishName = "Car",
            translations = mapOf(
                "en_ur" to "گاڑی", "en_hi" to "कार", "en_ar" to "سيارة", "en_es" to "Automóvil",
                "en_pt" to "Carro", "en_bn" to "গাড়ি", "en_ta" to "கார்", "en_te" to "కారు",
                "en_mr" to "गाडी", "en_gu" to "કાર"
            )
        ),
        ColoringPageItem(
            id = "vehicle_train", collectionId = "vehicles", assetPath = "coloring/col_vehicle_train.webp",
            englishName = "Train",
            translations = mapOf(
                "en_ur" to "ریل گاڑی", "en_hi" to "रेलगाड़ी", "en_ar" to "قطار", "en_es" to "Tren",
                "en_pt" to "Trem", "en_bn" to "ট্রেন", "en_ta" to "ரயில்", "en_te" to "రైలు",
                "en_mr" to "आगगाडी", "en_gu" to "ટ્રેન"
            )
        ),
        ColoringPageItem(
            id = "vehicle_airplane", collectionId = "vehicles", assetPath = "coloring/col_vehicle_airplane.webp",
            englishName = "Airplane",
            translations = mapOf(
                "en_ur" to "ہوائی جہاز", "en_hi" to "हवाई जहाज़", "en_ar" to "طائرة", "en_es" to "Avión",
                "en_pt" to "Avião", "en_bn" to "উড়োজাহাজ", "en_ta" to "விமானம்", "en_te" to "విమానం",
                "en_mr" to "विमान", "en_gu" to "વિમાન"
            )
        ),
        ColoringPageItem(
            id = "vehicle_boat", collectionId = "vehicles", assetPath = "coloring/col_vehicle_boat.webp",
            englishName = "Sailboat",
            translations = mapOf(
                "en_ur" to "کشتی", "en_hi" to "नाव", "en_ar" to "قارب", "en_es" to "Barco",
                "en_pt" to "Barco", "en_bn" to "নৌকা", "en_ta" to "படகு", "en_te" to "పడవ",
                "en_mr" to "होडी", "en_gu" to "હોડી"
            )
        ),
        // Dinosaurs
        ColoringPageItem(
            id = "dino_trex", collectionId = "dinosaurs", assetPath = "coloring/col_dino_trex.webp",
            englishName = "T-Rex",
            translations = mapOf(
                "en_ur" to "ڈائنوسار", "en_hi" to "डायनासोर", "en_ar" to "ديناصور", "en_es" to "Dinosaurio",
                "en_pt" to "Dinossauro", "en_bn" to "ডাইনোসর", "en_ta" to "டைனோசர்", "en_te" to "డైనోసార్",
                "en_mr" to "डायनासोर", "en_gu" to "ડાયનાસોર"
            )
        ),
        ColoringPageItem(
            id = "dino_bronto", collectionId = "dinosaurs", assetPath = "coloring/col_dino_bronto.webp",
            englishName = "Brontosaurus",
            translations = mapOf(
                "en_ur" to "لمبی گردن والا ڈائنوسار", "en_hi" to "ब्रोंटोसॉरस", "en_ar" to "برونتوصور", "en_es" to "Brontosaurio",
                "en_pt" to "Brontossauro", "en_bn" to "ব্রন্টোসরাস", "en_ta" to "பிராண்டோசரஸ்", "en_te" to "బ్రాంటోసారస్",
                "en_mr" to "ब्रॉन्टोसॉरस", "en_gu" to "બ્રોન્ટોસોરસ"
            )
        ),
        ColoringPageItem(
            id = "dino_stego", collectionId = "dinosaurs", assetPath = "coloring/col_dino_stego.webp",
            englishName = "Stegosaurus",
            translations = mapOf(
                "en_ur" to "اسٹیگوسارس", "en_hi" to "स्टेगोसॉरस", "en_ar" to "ستيغوصور", "en_es" to "Estegosaurio",
                "en_pt" to "Estegossauro", "en_bn" to "স্টেগোসরাস", "en_ta" to "ஸ்டெகோசரஸ்", "en_te" to "స్టెగోసారస్",
                "en_mr" to "स्टेगोसॉरस", "en_gu" to "સ્ટેગોસોરસ"
            )
        ),
        ColoringPageItem(
            id = "dino_tricera", collectionId = "dinosaurs", assetPath = "coloring/col_dino_tricera.webp",
            englishName = "Triceratops",
            translations = mapOf(
                "en_ur" to "تین سینگ والا ڈائنوسار", "en_hi" to "ट्राइसेराटॉप्स", "en_ar" to "تريسيراتوبس", "en_es" to "Triceratops",
                "en_pt" to "Tricerátops", "en_bn" to "ট্রাইসেরাটপস", "en_ta" to "ட்ரைசெராடாப்ஸ்", "en_te" to "ట్రైసెరాటాప్స్",
                "en_mr" to "ट्रायसेराटॉप्स", "en_gu" to "ટ્રાઇસેરાટોપ્સ"
            )
        ),
        // Space
        ColoringPageItem(
            id = "space_rocket", collectionId = "space", assetPath = "coloring/col_space_rocket.webp",
            englishName = "Rocket",
            translations = mapOf(
                "en_ur" to "راکٹ", "en_hi" to "रॉकेट", "en_ar" to "صاروخ", "en_es" to "Cohete",
                "en_pt" to "Foguete", "en_bn" to "রকেট", "en_ta" to "ராக்கெட்", "en_te" to "రాకెట్",
                "en_mr" to "रॉकेट", "en_gu" to "રોકેટ"
            )
        ),
        ColoringPageItem(
            id = "space_astronaut", collectionId = "space", assetPath = "coloring/col_space_astronaut.webp",
            englishName = "Astronaut",
            translations = mapOf(
                "en_ur" to "خلاباز", "en_hi" to "अंतरिक्ष यात्री", "en_ar" to "رائد فضاء", "en_es" to "Astronauta",
                "en_pt" to "Astronauta", "en_bn" to "মহাকাশচারী", "en_ta" to "விண்வெளி வீரர்", "en_te" to "వ్యోమగామి",
                "en_mr" to "अंतराळवीर", "en_gu" to "અવકાશયાત્રી"
            )
        ),
        ColoringPageItem(
            id = "space_ufo", collectionId = "space", assetPath = "coloring/col_space_ufo.webp",
            englishName = "Spaceship",
            translations = mapOf(
                "en_ur" to "خلائی جہاز", "en_hi" to "अंतरिक्ष यान", "en_ar" to "مركبة فضائية", "en_es" to "Nave espacial",
                "en_pt" to "Nave espacial", "en_bn" to "মহাকাশযান", "en_ta" to "விண்கலம்", "en_te" to "అంతరిక్ష నౌక",
                "en_mr" to "अंतराळयान", "en_gu" to "અવકાશયાન"
            )
        ),
        ColoringPageItem(
            id = "space_planets", collectionId = "space", assetPath = "coloring/col_space_planets.webp",
            englishName = "Planets",
            translations = mapOf(
                "en_ur" to "سیارے", "en_hi" to "ग्रह", "en_ar" to "كواكب", "en_es" to "Planetas",
                "en_pt" to "Planetas", "en_bn" to "গ্রহ", "en_ta" to "கோள்கள்", "en_te" to "గ్రహాలు",
                "en_mr" to "ग्रह", "en_gu" to "ગ્રહો"
            )
        ),
        // Food & Fruits
        ColoringPageItem(
            id = "food_cupcake", collectionId = "food", assetPath = "coloring/col_food_cupcake.webp",
            englishName = "Cupcake",
            translations = mapOf(
                "en_ur" to "کپ کیک", "en_hi" to "कपकेक", "en_ar" to "كعكة صغيرة", "en_es" to "Magdalena",
                "en_pt" to "Bolinho", "en_bn" to "কাপকেক", "en_ta" to "கப்கேக்", "en_te" to "కప్‌కేక్",
                "en_mr" to "कपकेक", "en_gu" to "કપકેક"
            )
        ),
        ColoringPageItem(
            id = "food_icecream", collectionId = "food", assetPath = "coloring/col_food_icecream.webp",
            englishName = "Ice Cream",
            translations = mapOf(
                "en_ur" to "آئس کریم", "en_hi" to "आइसक्रीम", "en_ar" to "مثلجات", "en_es" to "Helado",
                "en_pt" to "Sorvete", "en_bn" to "আইসক্রিম", "en_ta" to "ஐஸ்கிரீம்", "en_te" to "ఐస్ క్రీమ్",
                "en_mr" to "आईस्क्रीम", "en_gu" to "આઇસક્રીમ"
            )
        ),
        ColoringPageItem(
            id = "food_pizza", collectionId = "food", assetPath = "coloring/col_food_pizza.webp",
            englishName = "Pizza",
            translations = mapOf(
                "en_ur" to "پیزا", "en_hi" to "पिज़्ज़ा", "en_ar" to "بيتزا", "en_es" to "Pizza",
                "en_pt" to "Pizza", "en_bn" to "পিজা", "en_ta" to "பீட்சா", "en_te" to "పిజ్జా",
                "en_mr" to "पिझ्झा", "en_gu" to "પિઝા"
            )
        ),
        ColoringPageItem(
            id = "food_fruits", collectionId = "food", assetPath = "coloring/col_food_fruits.webp",
            englishName = "Fruit Basket",
            translations = mapOf(
                "en_ur" to "پھلوں کی ٹوکری", "en_hi" to "फलों की टोकरी", "en_ar" to "سلة فواكه", "en_es" to "Frutas",
                "en_pt" to "Frutas", "en_bn" to "ফলের ঝুড়ি", "en_ta" to "பழக்கூடை", "en_te" to "పండ్ల బుట్ట",
                "en_mr" to "फळांची टोपली", "en_gu" to "ફળોની ટોપલી"
            )
        ),
        // Nature & Sea
        ColoringPageItem(
            id = "sea_fish", collectionId = "nature", assetPath = "coloring/col_sea_fish.webp",
            englishName = "Fish",
            translations = mapOf(
                "en_ur" to "مچھلی", "en_hi" to "मछली", "en_ar" to "سمكة", "en_es" to "Pez",
                "en_pt" to "Peixe", "en_bn" to "মাছ", "en_ta" to "மீன்", "en_te" to "చేప",
                "en_mr" to "मासा", "en_gu" to "માછલી"
            )
        ),
        ColoringPageItem(
            id = "sea_whale", collectionId = "nature", assetPath = "coloring/col_sea_whale.webp",
            englishName = "Whale",
            translations = mapOf(
                "en_ur" to "وہیل مچھلی", "en_hi" to "व्हेल", "en_ar" to "حوت", "en_es" to "Ballena",
                "en_pt" to "Baleia", "en_bn" to "তিমি", "en_ta" to "திமிங்கலம்", "en_te" to "తిమింగలం",
                "en_mr" to "देवमासा", "en_gu" to "વ્હેલ"
            )
        ),
        ColoringPageItem(
            id = "nature_butterfly", collectionId = "nature", assetPath = "coloring/col_nature_butterfly.webp",
            englishName = "Butterfly",
            translations = mapOf(
                "en_ur" to "تتلی", "en_hi" to "तितली", "en_ar" to "فراشة", "en_es" to "Mariposa",
                "en_pt" to "Borboleta", "en_bn" to "প্রজাপতি", "en_ta" to "வண்ணத்துப்பூச்சி", "en_te" to "సీతాకోకచిలుక",
                "en_mr" to "फुलपाखरू", "en_gu" to "પતંગિયું"
            )
        ),
        ColoringPageItem(
            id = "nature_castle", collectionId = "nature", assetPath = "coloring/col_nature_castle.webp",
            englishName = "Castle",
            translations = mapOf(
                "en_ur" to "قلعہ", "en_hi" to "किला", "en_ar" to "قلعة", "en_es" to "Castillo",
                "en_pt" to "Castelo", "en_bn" to "দুর্গ", "en_ta" to "கோட்டை", "en_te" to "కోట",
                "en_mr" to "किल्ला", "en_gu" to "કિલ્લો"
            )
        ),
        // Free Draw Blank Notebook
        ColoringPageItem(
            id = "free_blank_notebook", collectionId = "freedraw", assetPath = "",
            englishName = "Blank Sketchbook",
            translations = mapOf(
                "en_ur" to "خالی ڈرائنگ بک", "en_hi" to "खाली ड्राइंग बुक", "en_ar" to "دفتر رسم فارغ",
                "en_es" to "Dibujo Libre", "en_pt" to "Desenho Livre", "en_bn" to "খালি ড্রয়িং খাতা",
                "en_ta" to "இலவச ஓவியம்", "en_te" to "ఖాళీ డ్రాయింగ్ బుక్",
                "en_mr" to "कोरी चित्रकला वही", "en_gu" to "ખાલી ડ્રોઇંગ બુક"
            )
        )
    )

    val studioColors: List<Pair<String, Color>> = listOf(
        "Red" to Color(0xFFEF4444),
        "Coral" to Color(0xFFFB7185),
        "Orange" to Color(0xFFF97316),
        "Amber" to Color(0xFFF59E0B),
        "Yellow" to Color(0xFFFACC15),
        "Lime" to Color(0xFF84CC16),
        "Green" to Color(0xFF22C55E),
        "Emerald" to Color(0xFF10B981),
        "Teal" to Color(0xFF14B8A6),
        "Cyan" to Color(0xFF06B6D4),
        "Sky" to Color(0xFF38BDF8),
        "Blue" to Color(0xFF3B82F6),
        "Indigo" to Color(0xFF6366F1),
        "Purple" to Color(0xFF9333EA),
        "Magenta" to Color(0xFFD946EF),
        "Pink" to Color(0xFFEC4899),
        "Peach" to Color(0xFFFDBA74),
        "Brown" to Color(0xFF92400E),
        "Slate" to Color(0xFF475569),
        "Black" to Color(0xFF111827)
    )

    val neonColors: List<Pair<String, Color>> = listOf(
        "Neon Pink" to Color(0xFFFF2E93),
        "Electric Cyan" to Color(0xFF00F0FF),
        "Laser Lime" to Color(0xFF39FF14),
        "Solar Yellow" to Color(0xFFFFEA00),
        "Plasma Orange" to Color(0xFFFF6B00),
        "Ultra Violet" to Color(0xFFBC13FE),
        "Cyber Blue" to Color(0xFF2979FF),
        "Hot Red" to Color(0xFFFF1744),
        "Mint Glow" to Color(0xFF00FFA3),
        "Ice White" to Color(0xFFFFFFFF)
    )

    val stickerStamps: List<StickerStampItem> = listOf(
        StickerStampItem("st_star", "Stars", "⭐", "Star", 0xFFFACC15),
        StickerStampItem("st_sparkle", "Stars", "✨", "Sparkle", 0xFFF59E0B),
        StickerStampItem("st_rainbow", "Stars", "🌈", "Rainbow", 0xFF38BDF8),
        StickerStampItem("st_heart", "Stars", "❤️", "Heart", 0xFFEF4444),
        StickerStampItem("st_crown", "Stars", "👑", "Crown", 0xFFEAB308),
        StickerStampItem("st_sun", "Nature", "☀️", "Sun", 0xFFFBBF24),
        StickerStampItem("st_flower", "Nature", "🌸", "Flower", 0xFFEC4899),
        StickerStampItem("st_butterfly", "Nature", "🦋", "Butterfly", 0xFF3B82F6),
        StickerStampItem("st_cloud", "Nature", "☁️", "Cloud", 0xFF94A3B8),
        StickerStampItem("st_tree", "Nature", "🌳", "Tree", 0xFF22C55E),
        StickerStampItem("st_cat", "Animals", "🐱", "Cat", 0xFFF97316),
        StickerStampItem("st_dog", "Animals", "🐶", "Dog", 0xFFA16207),
        StickerStampItem("st_dino", "Animals", "🦕", "Dino", 0xFF16A34A),
        StickerStampItem("st_fish", "Animals", "🐠", "Fish", 0xFF06B6D4),
        StickerStampItem("st_bee", "Animals", "🐝", "Bee", 0xFFEAB308),
        StickerStampItem("st_apple", "Food", "🍎", "Apple", 0xFFDC2626),
        StickerStampItem("st_cupcake", "Food", "🧁", "Cupcake", 0xFFEC4899),
        StickerStampItem("st_ice", "Food", "🍦", "Ice Cream", 0xFFF472B6),
        StickerStampItem("st_pizza", "Food", "🍕", "Pizza", 0xFFF97316),
        StickerStampItem("st_berry", "Food", "🍓", "Strawberry", 0xFFE11D48),
        StickerStampItem("st_rocket", "Fun", "🚀", "Rocket", 0xFF6366F1),
        StickerStampItem("st_balloon", "Fun", "🎈", "Balloon", 0xFFEF4444),
        StickerStampItem("st_music", "Fun", "🎵", "Music", 0xFF8B5CF6),
        StickerStampItem("st_smile", "Fun", "😊", "Smile", 0xFFF59E0B),
        StickerStampItem("st_party", "Fun", "🎉", "Party", 0xFFEC4899)
    )

    val pixelTemplates: List<PixelArtTemplate> = listOf(
        PixelArtTemplate(
            id = "px_heart",
            title = "Heart",
            emoji = "❤️",
            gridSize = 10,
            palette = listOf(Color(0xFFEF4444), Color(0xFFFCA5A5), Color(0xFFB91C1C)),
            rows = listOf(
                "0000000000",
                "0110000110",
                "1211001111",
                "1211111111",
                "1111111111",
                "0111111130",
                "0011111300",
                "0001113000",
                "0000130000",
                "0000000000"
            )
        ),
        PixelArtTemplate(
            id = "px_smile",
            title = "Happy Sun",
            emoji = "😊",
            gridSize = 10,
            palette = listOf(Color(0xFFFACC15), Color(0xFF1F2937), Color(0xFFFB7185), Color(0xFFF59E0B)),
            rows = listOf(
                "0001111000",
                "0011111100",
                "0111111110",
                "0112112110",
                "0111111110",
                "0131111310",
                "0112112110",
                "0111221110",
                "0011111100",
                "0004444000"
            )
        ),
        PixelArtTemplate(
            id = "px_rainbow",
            title = "Rainbow",
            emoji = "🌈",
            gridSize = 10,
            palette = listOf(
                Color(0xFFEF4444), Color(0xFFF97316), Color(0xFFFACC15),
                Color(0xFF22C55E), Color(0xFF3B82F6), Color(0xFF9333EA), Color(0xFF93C5FD)
            ),
            rows = listOf(
                "0011111100",
                "0112222110",
                "1122332211",
                "1223343221",
                "1233444321",
                "1234555431",
                "1234565431",
                "7770000777",
                "7777007777",
                "0770000770"
            )
        ),
        PixelArtTemplate(
            id = "px_cat",
            title = "Cute Cat",
            emoji = "🐱",
            gridSize = 10,
            palette = listOf(Color(0xFFF59E0B), Color(0xFFFDE68A), Color(0xFF1F2937), Color(0xFFEC4899)),
            rows = listOf(
                "0100000010",
                "0110000110",
                "0141111410",
                "0111111110",
                "0113113110",
                "0111441110",
                "0122112210",
                "0011111100",
                "0012222100",
                "0001111000"
            )
        ),
        PixelArtTemplate(
            id = "px_rocket",
            title = "Rocket",
            emoji = "🚀",
            gridSize = 10,
            palette = listOf(Color(0xFFEF4444), Color(0xFFE2E8F0), Color(0xFF38BDF8), Color(0xFFF59E0B)),
            rows = listOf(
                "0000110000",
                "0001111000",
                "0002222000",
                "0002332000",
                "0002332000",
                "0012222100",
                "0112222110",
                "0101111010",
                "0004444000",
                "0000440000"
            )
        ),
        PixelArtTemplate(
            id = "px_flower",
            title = "Flower",
            emoji = "🌸",
            gridSize = 10,
            palette = listOf(Color(0xFFEC4899), Color(0xFFFACC15), Color(0xFF22C55E), Color(0xFF15803D)),
            rows = listOf(
                "0001111000",
                "0011111100",
                "0111221110",
                "0112222110",
                "0111221110",
                "0011111100",
                "0000330000",
                "0044334400",
                "0004334000",
                "0000330000"
            )
        ),
        PixelArtTemplate(
            id = "px_cupcake",
            title = "Cupcake",
            emoji = "🧁",
            gridSize = 10,
            palette = listOf(Color(0xFFEF4444), Color(0xFFF472B6), Color(0xFFFEF08A), Color(0xFF38BDF8)),
            rows = listOf(
                "0000110000",
                "0002222000",
                "0022322200",
                "0222223220",
                "0223222220",
                "0044444400",
                "0043434400",
                "0004444000",
                "0004344000",
                "0000000000"
            )
        ),
        PixelArtTemplate(
            id = "px_crown",
            title = "Crown",
            emoji = "👑",
            gridSize = 10,
            palette = listOf(Color(0xFFFACC15), Color(0xFFF59E0B), Color(0xFFEF4444), Color(0xFF3B82F6)),
            rows = listOf(
                "0000000000",
                "0000110000",
                "0100110010",
                "0110110110",
                "0111111110",
                "0131441310",
                "0111111110",
                "0222222220",
                "0000000000",
                "0000000000"
            )
        ),
        PixelArtTemplate(
            id = "px_butterfly",
            title = "Butterfly",
            emoji = "🦋",
            gridSize = 10,
            palette = listOf(Color(0xFF9333EA), Color(0xFF38BDF8), Color(0xFF1F2937), Color(0xFFFACC15)),
            rows = listOf(
                "0110000110",
                "1141001411",
                "1111331111",
                "1221331221",
                "0111331110",
                "0011331100",
                "0121331210",
                "0110330110",
                "0000330000",
                "0000000000"
            )
        ),
        PixelArtTemplate(
            id = "px_free",
            title = "Free Grid",
            emoji = "🎨",
            gridSize = 10,
            palette = listOf(
                Color(0xFFEF4444), Color(0xFFF97316), Color(0xFFFACC15),
                Color(0xFF22C55E), Color(0xFF3B82F6), Color(0xFF9333EA), Color(0xFFEC4899)
            ),
            rows = List(10) { "0000000000" }
        )
    )

    val mandalaNames: List<Pair<String, String>> = listOf(
        "lotus" to "Lotus Bloom",
        "sunburst" to "Sunburst Star",
        "compass" to "Ocean Compass",
        "butterfly_wheel" to "Petal Wheel",
        "royal_crown" to "Royal Gem",
        "snowflake" to "Magic Crystal"
    )

    // Normalized (0.15..0.85) guided strokes for Numbers 0-10 and Letters A-Z
    val tracingSpecs: List<TracingCharacterSpec> by lazy {
        buildList {
            // Numbers 0..10
            add(TracingCharacterSpec("0", "Zero", true, listOf(circleArc(0.50f, 0.50f, 0.24f, 0.34f, 0f, 360f, 18))))
            add(TracingCharacterSpec("1", "One", true, listOf(listOf(0.38f to 0.28f, 0.52f to 0.16f, 0.52f to 0.84f), listOf(0.36f to 0.84f, 0.68f to 0.84f))))
            add(TracingCharacterSpec("2", "Two", true, listOf(listOf(0.28f to 0.32f, 0.36f to 0.18f, 0.54f to 0.16f, 0.70f to 0.28f, 0.66f to 0.46f, 0.48f to 0.64f, 0.28f to 0.84f, 0.74f to 0.84f))))
            add(TracingCharacterSpec("3", "Three", true, listOf(listOf(0.30f to 0.22f, 0.52f to 0.16f, 0.70f to 0.28f, 0.58f to 0.46f, 0.44f to 0.49f, 0.64f to 0.54f, 0.72f to 0.72f, 0.52f to 0.84f, 0.30f to 0.78f))))
            add(TracingCharacterSpec("4", "Four", true, listOf(listOf(0.60f to 0.16f, 0.26f to 0.60f, 0.74f to 0.60f), listOf(0.60f to 0.16f, 0.60f to 0.84f))))
            add(TracingCharacterSpec("5", "Five", true, listOf(listOf(0.68f to 0.18f, 0.34f to 0.18f, 0.32f to 0.46f, 0.54f to 0.44f, 0.70f to 0.58f, 0.64f to 0.78f, 0.46f to 0.84f, 0.28f to 0.76f))))
            add(TracingCharacterSpec("6", "Six", true, listOf(listOf(0.64f to 0.20f, 0.44f to 0.18f, 0.30f to 0.38f, 0.28f to 0.66f, 0.44f to 0.84f, 0.66f to 0.78f, 0.70f to 0.58f, 0.52f to 0.48f, 0.30f to 0.58f))))
            add(TracingCharacterSpec("7", "Seven", true, listOf(listOf(0.28f to 0.18f, 0.72f to 0.18f, 0.42f to 0.84f))))
            add(TracingCharacterSpec("8", "Eight", true, listOf(
                listOf(0.50f to 0.48f, 0.32f to 0.34f, 0.36f to 0.20f, 0.50f to 0.16f, 0.64f to 0.20f, 0.68f to 0.34f, 0.50f to 0.48f, 0.30f to 0.64f, 0.36f to 0.80f, 0.50f to 0.84f, 0.64f to 0.80f, 0.70f to 0.64f, 0.50f to 0.48f)
            )))
            add(TracingCharacterSpec("9", "Nine", true, listOf(listOf(0.68f to 0.38f, 0.58f to 0.20f, 0.40f to 0.18f, 0.30f to 0.34f, 0.42f to 0.50f, 0.64f to 0.44f, 0.68f to 0.38f, 0.60f to 0.66f, 0.44f to 0.84f))))
            add(TracingCharacterSpec("10", "Ten", true, listOf(
                listOf(0.22f to 0.28f, 0.30f to 0.18f, 0.30f to 0.82f),
                circleArc(0.66f, 0.50f, 0.18f, 0.32f, 0f, 360f, 16)
            )))

            // Letters A..Z
            add(TracingCharacterSpec("A", "Letter A", false, listOf(listOf(0.50f to 0.16f, 0.24f to 0.84f), listOf(0.50f to 0.16f, 0.76f to 0.84f), listOf(0.34f to 0.58f, 0.66f to 0.58f))))
            add(TracingCharacterSpec("B", "Letter B", false, listOf(listOf(0.30f to 0.16f, 0.30f to 0.84f), listOf(0.30f to 0.16f, 0.58f to 0.18f, 0.68f to 0.32f, 0.56f to 0.48f, 0.30f to 0.48f, 0.62f to 0.52f, 0.72f to 0.68f, 0.58f to 0.84f, 0.30f to 0.84f))))
            add(TracingCharacterSpec("C", "Letter C", false, listOf(listOf(0.70f to 0.28f, 0.54f to 0.16f, 0.34f to 0.26f, 0.26f to 0.50f, 0.34f to 0.74f, 0.54f to 0.84f, 0.70f to 0.72f))))
            add(TracingCharacterSpec("D", "Letter D", false, listOf(listOf(0.28f to 0.16f, 0.28f to 0.84f), listOf(0.28f to 0.16f, 0.56f to 0.20f, 0.74f to 0.38f, 0.74f to 0.62f, 0.56f to 0.80f, 0.28f to 0.84f))))
            add(TracingCharacterSpec("E", "Letter E", false, listOf(listOf(0.30f to 0.16f, 0.30f to 0.84f), listOf(0.30f to 0.16f, 0.70f to 0.16f), listOf(0.30f to 0.50f, 0.64f to 0.50f), listOf(0.30f to 0.84f, 0.70f to 0.84f))))
            add(TracingCharacterSpec("F", "Letter F", false, listOf(listOf(0.30f to 0.16f, 0.30f to 0.84f), listOf(0.30f to 0.16f, 0.72f to 0.16f), listOf(0.30f to 0.50f, 0.64f to 0.50f))))
            add(TracingCharacterSpec("G", "Letter G", false, listOf(listOf(0.70f to 0.28f, 0.54f to 0.16f, 0.32f to 0.26f, 0.26f to 0.50f, 0.34f to 0.76f, 0.56f to 0.84f, 0.72f to 0.70f, 0.72f to 0.52f, 0.52f to 0.52f))))
            add(TracingCharacterSpec("H", "Letter H", false, listOf(listOf(0.28f to 0.16f, 0.28f to 0.84f), listOf(0.72f to 0.16f, 0.72f to 0.84f), listOf(0.28f to 0.50f, 0.72f to 0.50f))))
            add(TracingCharacterSpec("I", "Letter I", false, listOf(listOf(0.34f to 0.16f, 0.66f to 0.16f), listOf(0.50f to 0.16f, 0.50f to 0.84f), listOf(0.34f to 0.84f, 0.66f to 0.84f))))
            add(TracingCharacterSpec("J", "Letter J", false, listOf(listOf(0.34f to 0.16f, 0.70f to 0.16f), listOf(0.58f to 0.16f, 0.58f to 0.66f, 0.46f to 0.84f, 0.30f to 0.76f))))
            add(TracingCharacterSpec("K", "Letter K", false, listOf(listOf(0.30f to 0.16f, 0.30f to 0.84f), listOf(0.72f to 0.16f, 0.30f to 0.52f), listOf(0.34f to 0.48f, 0.72f to 0.84f))))
            add(TracingCharacterSpec("L", "Letter L", false, listOf(listOf(0.30f to 0.16f, 0.30f to 0.84f, 0.72f to 0.84f))))
            add(TracingCharacterSpec("M", "Letter M", false, listOf(listOf(0.22f to 0.84f, 0.22f to 0.18f, 0.50f to 0.56f, 0.78f to 0.18f, 0.78f to 0.84f))))
            add(TracingCharacterSpec("N", "Letter N", false, listOf(listOf(0.28f to 0.84f, 0.28f to 0.16f, 0.72f to 0.84f, 0.72f to 0.16f))))
            add(TracingCharacterSpec("O", "Letter O", false, listOf(circleArc(0.50f, 0.50f, 0.26f, 0.34f, 0f, 360f, 18))))
            add(TracingCharacterSpec("P", "Letter P", false, listOf(listOf(0.30f to 0.16f, 0.30f to 0.84f), listOf(0.30f to 0.16f, 0.58f to 0.18f, 0.70f to 0.32f, 0.58f to 0.50f, 0.30f to 0.50f))))
            add(TracingCharacterSpec("Q", "Letter Q", false, listOf(circleArc(0.50f, 0.48f, 0.25f, 0.31f, 0f, 360f, 16), listOf(0.54f to 0.62f, 0.76f to 0.84f))))
            add(TracingCharacterSpec("R", "Letter R", false, listOf(listOf(0.30f to 0.16f, 0.30f to 0.84f), listOf(0.30f to 0.16f, 0.58f to 0.18f, 0.68f to 0.32f, 0.56f to 0.50f, 0.30f to 0.50f), listOf(0.46f to 0.50f, 0.72f to 0.84f))))
            add(TracingCharacterSpec("S", "Letter S", false, listOf(listOf(0.68f to 0.26f, 0.50f to 0.16f, 0.32f to 0.26f, 0.36f to 0.44f, 0.54f to 0.52f, 0.70f to 0.64f, 0.64f to 0.80f, 0.46f to 0.84f, 0.28f to 0.74f))))
            add(TracingCharacterSpec("T", "Letter T", false, listOf(listOf(0.24f to 0.16f, 0.76f to 0.16f), listOf(0.50f to 0.16f, 0.50f to 0.84f))))
            add(TracingCharacterSpec("U", "Letter U", false, listOf(listOf(0.28f to 0.16f, 0.28f to 0.64f, 0.38f to 0.80f, 0.50f to 0.84f, 0.62f to 0.80f, 0.72f to 0.64f, 0.72f to 0.16f))))
            add(TracingCharacterSpec("V", "Letter V", false, listOf(listOf(0.24f to 0.16f, 0.50f to 0.84f, 0.76f to 0.16f))))
            add(TracingCharacterSpec("W", "Letter W", false, listOf(listOf(0.18f to 0.18f, 0.32f to 0.84f, 0.50f to 0.44f, 0.68f to 0.84f, 0.82f to 0.18f))))
            add(TracingCharacterSpec("X", "Letter X", false, listOf(listOf(0.26f to 0.16f, 0.74f to 0.84f), listOf(0.74f to 0.16f, 0.26f to 0.84f))))
            add(TracingCharacterSpec("Y", "Letter Y", false, listOf(listOf(0.24f to 0.16f, 0.50f to 0.50f), listOf(0.76f to 0.16f, 0.50f to 0.50f, 0.50f to 0.84f))))
            add(TracingCharacterSpec("Z", "Letter Z", false, listOf(listOf(0.26f to 0.18f, 0.74f to 0.18f, 0.26f to 0.82f, 0.74f to 0.82f))))
        }
    }

    private fun circleArc(
        cx: Float,
        cy: Float,
        rx: Float,
        ry: Float,
        startDeg: Float,
        sweepDeg: Float,
        steps: Int
    ): List<Pair<Float, Float>> {
        return (0..steps).map { i ->
            val deg = startDeg - 90f + (sweepDeg * i / steps)
            val rad = Math.toRadians(deg.toDouble())
            (cx + (rx * kotlin.math.cos(rad)).toFloat()) to (cy + (ry * kotlin.math.sin(rad)).toFloat())
        }
    }
}

object ColoringGalleryStorage {

    private fun galleryDir(context: Context): File {
        val dir = File(context.filesDir, "coloring_gallery")
        if (!dir.exists()) dir.mkdirs()
        return dir
    }

    fun saveArtwork(context: Context, bitmap: Bitmap, titleSlug: String): Boolean {
        return try {
            val safe = titleSlug.lowercase().replace(Regex("[^a-z0-9]+"), "_").trim('_').ifBlank { "art" }
            val ts = System.currentTimeMillis()
            val fileName = "${safe}_$ts.png"
            val internalFile = File(galleryDir(context), fileName)
            FileOutputStream(internalFile).use { out ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 95, out)
            }
            // Also export to device Photos gallery via MediaStore (Android 10+ scoped storage safe)
            try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    val values = ContentValues().apply {
                        put(MediaStore.Images.Media.DISPLAY_NAME, "SeekhAI_$fileName")
                        put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                        put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/SeekhAIAcademy")
                    }
                    val uri = context.contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                    if (uri != null) {
                        context.contentResolver.openOutputStream(uri)?.use { out ->
                            bitmap.compress(Bitmap.CompressFormat.PNG, 95, out)
                        }
                    }
                }
            } catch (_: Exception) {
            }
            true
        } catch (_: Exception) {
            false
        }
    }

    fun loadSavedArtworks(context: Context): List<SavedArtworkEntry> {
        val dir = galleryDir(context)
        return dir.listFiles { f -> f.isFile && f.extension.equals("png", ignoreCase = true) }
            ?.sortedByDescending { it.lastModified() }
            ?.map { f ->
                val rawTitle = f.nameWithoutExtension.substringBeforeLast("_").replace("_", " ")
                    .replaceFirstChar { it.uppercase() }
                SavedArtworkEntry(file = f, title = rawTitle, timestampMs = f.lastModified())
            } ?: emptyList()
    }

    fun deleteArtwork(entry: SavedArtworkEntry): Boolean {
        return try {
            entry.file.delete()
        } catch (_: Exception) {
            false
        }
    }

    fun decodeThumbnail(file: File): Bitmap? {
        return try {
            BitmapFactory.decodeFile(file.absolutePath)
        } catch (_: Exception) {
            null
        }
    }
}
