package com.example.data.engine

import com.example.data.model.TacticsConfig

data class PitchSpot(val x: Float, val y: Float)

data class FormationDef(
    val name: String,
    val spots: List<PitchSpot>, // Normalized 0..1 inside pitch (GK bottom -> ST top)
    val scoredFactor: Double,
    val concededFactor: Double,
    val slotPosCodes: List<String> = emptyList(),
)

data class SliderDef(
    val key: String,
    val label: String,
    val max: Int,
    val getter: (TacticsConfig) -> Int,
    val updater: (TacticsConfig, Int) -> TacticsConfig,
)

data class InjuryDef(
    val name: String,
    val minMatches: Int,
    val maxMatches: Int,
)

object GameConstants {
    val CLUBS = listOf(
        "نسور الدلتا",
        "أمواج الإسكندرية",
        "صقور الصعيد",
        "نجوم القناة",
        "فرسان سيناء",
        "أسود الواحات",
        "رعد القاهرة",
        "ذئاب الفيوم",
    )

    val CLUB_COLORS = listOf(
        0xFFE63946L, // crimson
        0xFF1D9BF0L, // sky blue
        0xFFF4A261L, // warm amber
        0xFF8E5CF7L, // royal violet
        0xFF2A9D8FL, // sea teal
        0xFFFF6B9DL, // rose
        0xFFD4A017L, // gold
        0xFF64748BL, // steel slate
    )

    val CLUB_MONOS = listOf("ن", "أ", "ص", "ج", "ف", "و", "ر", "ذ")

    val CLUB_CITIES = listOf(
        "الدلتا", "الإسكندرية", "الصعيد", "القناة", "سيناء", "الواحات", "القاهرة", "الفيوم"
    )

    val FIRST_NAMES = listOf(
        "أحمد", "كريم", "محمود", "يوسف", "عمر", "زياد", "طارق", "سيف", "ياسين", "حسام"
    )

    val FAMILY_NAMES = listOf(
        "منصور", "رضوان", "الجندي", "عزت", "فهمي", "سالم", "الديب", "نصار", "حجازي", "الباز"
    )

    // Realistic 28-player squad template (3 GK, 8 DEF, 9 MID, 8 ATT)
    val DEFAULT_POSITIONS = listOf(
        // Starting XI
        "حارس",
        "دفاع", "دفاع", "دفاع", "دفاع",
        "وسط", "وسط", "وسط",
        "هجوم", "هجوم", "هجوم",
        // Bench & Squad Depth (17 backups for realistic rotation & injuries)
        "حارس", "حارس",
        "دفاع", "دفاع", "دفاع", "دفاع",
        "وسط", "وسط", "وسط", "وسط", "وسط", "وسط",
        "هجوم", "هجوم", "هجوم", "هجوم", "هجوم",
    )

    val GROUP_POS = mapOf(
        "حارس" to listOf("GK"),
        "دفاع" to listOf("CB", "RB", "LB", "RWB", "LWB"),
        "وسط" to listOf("DM", "CM", "AM", "RM", "LM"),
        "هجوم" to listOf("RW", "LW", "SS", "ST"),
    )

    val TRAITS = listOf(
        "قائد بالفطرة",
        "هادي ومركز",
        "عصبي",
        "طموح",
        "مجتهد في التمرين",
        "بيحب الماتشات الكبيرة",
    )

    // Normalized to true physical pitch space (x: 0 = left flank, 1 = right flank; y: 0 = opponent goal, 1 = own goal)
    val FORMATIONS = listOf(
        FormationDef(
            name = "4-3-3",
            spots = listOf(
                PitchSpot(0.50f, 0.88f), // GK
                PitchSpot(0.86f, 0.67f), // RB (right flank)
                PitchSpot(0.63f, 0.70f), // CB (right-center)
                PitchSpot(0.37f, 0.70f), // CB (left-center)
                PitchSpot(0.14f, 0.67f), // LB (left flank)
                PitchSpot(0.76f, 0.44f), // CM (right)
                PitchSpot(0.50f, 0.48f), // DM
                PitchSpot(0.24f, 0.44f), // CM (left)
                PitchSpot(0.81f, 0.18f), // RW (right wing)
                PitchSpot(0.50f, 0.12f), // ST
                PitchSpot(0.19f, 0.18f), // LW (left wing)
            ),
            scoredFactor = 1.0,
            concededFactor = 1.0,
            slotPosCodes = listOf("GK", "RB", "CB", "CB", "LB", "CM", "DM", "CM", "RW", "ST", "LW"),
        ),
        FormationDef(
            name = "4-4-2",
            spots = listOf(
                PitchSpot(0.50f, 0.88f), // GK
                PitchSpot(0.86f, 0.67f), // RB (right flank)
                PitchSpot(0.63f, 0.70f), // CB
                PitchSpot(0.37f, 0.70f), // CB
                PitchSpot(0.14f, 0.67f), // LB (left flank)
                PitchSpot(0.65f, 0.44f), // CM (right)
                PitchSpot(0.35f, 0.44f), // CM (left)
                PitchSpot(0.15f, 0.36f), // LM (left flank)
                PitchSpot(0.85f, 0.36f), // RM (right flank)
                PitchSpot(0.64f, 0.14f), // ST (right)
                PitchSpot(0.36f, 0.14f), // ST (left)
            ),
            scoredFactor = 0.95,
            concededFactor = 0.90,
            slotPosCodes = listOf("GK", "RB", "CB", "CB", "LB", "CM", "CM", "LM", "RM", "ST", "ST"),
        ),
        FormationDef(
            name = "3-5-2",
            spots = listOf(
                PitchSpot(0.50f, 0.88f), // GK
                PitchSpot(0.76f, 0.69f), // CB (right)
                PitchSpot(0.50f, 0.72f), // CB (center)
                PitchSpot(0.24f, 0.69f), // CB (left)
                PitchSpot(0.14f, 0.43f), // LWB (left flank)
                PitchSpot(0.69f, 0.46f), // CM (right)
                PitchSpot(0.50f, 0.50f), // DM
                PitchSpot(0.31f, 0.46f), // CM (left)
                PitchSpot(0.86f, 0.43f), // RWB (right flank)
                PitchSpot(0.64f, 0.14f), // ST (right)
                PitchSpot(0.36f, 0.14f), // ST (left)
            ),
            scoredFactor = 1.10,
            concededFactor = 1.08,
            slotPosCodes = listOf("GK", "CB", "CB", "CB", "LWB", "CM", "DM", "CM", "RWB", "ST", "ST"),
        ),
    )

    val PASSING_LINKS = listOf(
        0 to 2, 0 to 3, 1 to 2, 2 to 3, 3 to 4,
        1 to 5, 2 to 5, 2 to 6, 3 to 6, 3 to 7, 4 to 7,
        5 to 6, 6 to 7,
        5 to 8, 5 to 9, 6 to 9, 7 to 9, 7 to 10
    )

    val MENTALITIES = listOf("دفاعي جداً", "دفاعي", "متوازن", "هجومي", "هجومي جداً")
    val DEF_STYLES = listOf("متوازن", "ضغط عند اللمسة التقيلة", "ضغط بعد فقد الكرة", "ضغط مستمر", "تراجع للخلف")
    val BUILD_STYLES = listOf("متوازن", "بطيء", "كرات طويلة", "سريع")
    val CHANCE_STYLES = listOf("متوازن", "استحواذ", "تمرير مباشر", "انطلاقات للأمام")

    val MENTALITY_EFFECTS = listOf(
        0.70 to 0.65,
        0.85 to 0.80,
        1.00 to 1.00,
        1.15 to 1.12,
        1.30 to 1.30,
    )
    val DEF_EFFECTS = listOf(
        1.00 to 1.00,
        1.02 to 0.97,
        1.05 to 0.97,
        1.12 to 1.03,
        0.90 to 0.88,
    )
    val BUILD_EFFECTS = listOf(
        1.00 to 1.00,
        0.95 to 0.93,
        1.04 to 1.05,
        1.08 to 1.07,
    )
    val CHANCE_EFFECTS = listOf(
        1.00 to 1.00,
        0.98 to 0.95,
        1.03 to 1.02,
        1.08 to 1.07,
    )

    val SLIDERS = listOf(
        SliderDef("width", "عرض الدفاع", 10, { it.defWidth }, { t, v -> t.copy(defWidth = v) }),
        SliderDef("depth", "عمق الدفاع", 10, { it.defDepth }, { t, v -> t.copy(defDepth = v) }),
        SliderDef("awidth", "عرض الهجوم", 10, { it.attWidth }, { t, v -> t.copy(attWidth = v) }),
        SliderDef("box", "لاعيبة في منطقة الجزاء", 10, { it.boxPlayers }, { t, v -> t.copy(boxPlayers = v) }),
        SliderDef("corners", "الركنيات", 5, { it.corners }, { t, v -> t.copy(corners = v) }),
        SliderDef("free", "الضربات الحرة", 5, { it.freeKicks }, { t, v -> t.copy(freeKicks = v) }),
    )

    val INJURIES = listOf(
        InjuryDef("شد عضلي بسيط", 1, 2),
        InjuryDef("إجهاد بالعضلة الضامة", 1, 3),
        InjuryDef("ارتجاج خفيف (بروتوكول أمان)", 1, 2),
        InjuryDef("التواء في الكاحل", 2, 4),
        InjuryDef("شد في عضلة السمانة", 2, 4),
        InjuryDef("تمزق في العضلة الخلفية", 3, 6),
        InjuryDef("التواء في أربطة الركبة", 6, 11),
        InjuryDef("قطع في الرباط الصليبي", 18, 26),
    )

    val HALFTIME_TALK_MULTIPLIERS = listOf(
        1.20 to 1.15, // اضغطوا وهاجموا
        0.85 to 0.80, // اقفلوا ورا
        1.05 to 1.00, // كملوا كده
    )

    // Phase 2 FM Upgrade: Tactical Player Roles & Set-Piece Routines
    val ROLE_OPTIONS: Map<String, List<String>> = mapOf(
        "حارس" to listOf("حارس تقليدي", "حارس ليبرو"),
        "دفاع" to listOf("مدافع صلب", "مدافع بنّاء", "مدافع قاطع", "ظهير تقليدي", "ظهير دفاعي", "ظهير هجومي", "ظهير مقلوب", "جناح دفاعي متكامل"),
        "وسط" to listOf("ارتكاز قاطع", "صانع ألعاب عميق", "محور مزدوج", "بوكس تو بوكس", "صانع ألعاب", "محور متقدم", "صانع ألعاب متقدم", "وسط متقدم ضاغط", "جناح مقلوب", "جناح تقليدي", "وسط عريض"),
        "هجوم" to listOf("مهاجم داخلي", "جناح تقليدي", "جناح صانع", "مهاجم متأخر", "قنّاص", "مهاجم محطة", "مهاجم متحرك", "مهاجم وهمي", "مهاجم ضاغط"),
    )

    // Pair(attackMultiplier, concededMultiplier) per role
    val ROLE_EFFECTS: Map<String, Pair<Double, Double>> = mapOf(
        "حارس تقليدي" to (0.99 to 0.985),
        "حارس ليبرو" to (1.015 to 0.99),
        "مدافع صلب" to (0.99 to 0.98),
        "مدافع بنّاء" to (1.015 to 1.00),
        "مدافع قاطع" to (0.992 to 0.978),
        "ظهير تقليدي" to (1.00 to 0.995),
        "ظهير دفاعي" to (0.985 to 0.98),
        "ظهير هجومي" to (1.022 to 1.015),
        "ظهير مقلوب" to (1.012 to 0.988),
        "جناح دفاعي متكامل" to (1.024 to 1.012),
        "جناح دفاعي مقلوب" to (1.014 to 0.99),
        "ارتكاز قاطع" to (0.99 to 0.975),
        "صانع ألعاب عميق" to (1.018 to 0.998),
        "محور مزدوج" to (1.00 to 0.988),
        "بوكس تو بوكس" to (1.012 to 0.995),
        "صانع ألعاب" to (1.025 to 1.01),
        "محور متقدم" to (1.018 to 1.006),
        "صانع ألعاب متقدم" to (1.026 to 1.01),
        "وسط متقدم ضاغط" to (1.014 to 0.99),
        "وسط عريض" to (1.01 to 0.998),
        "جناح مقلوب" to (1.024 to 1.008),
        "جناح تقليدي" to (1.015 to 1.00),
        "جناح صانع" to (1.02 to 1.005),
        "مهاجم داخلي" to (1.026 to 1.007),
        "مهاجم متأخر" to (1.022 to 1.002),
        "قنّاص" to (1.025 to 1.005),
        "مهاجم محطة" to (1.015 to 0.995),
        "مهاجم متحرك" to (1.02 to 0.998),
        "مهاجم وهمي" to (1.02 to 0.995),
        "مهاجم ضاغط" to (1.012 to 0.985),
    )

    val CORNER_ROUTINES = listOf("متوازن", "القائم القريب", "القائم البعيد", "ركنية قصيرة")
    val FREE_KICK_ROUTINES = listOf("تسديدة مباشرة", "عرضية عالية", "تمريرة سريعة")
}

