package com.omari.bobo

import androidx.compose.ui.graphics.Color

const val PIf = 3.1415927f
const val TAU = 6.2831855f

/** kind: 0 = بوبو (هوائي) ، 1 = ميمي (قطة) ، 2 = زغبول (وحش بقرون) */
class Species(
    val kind: Int,
    val nameAr: String,
    val main: Color,
    val light: Color,
    val dark: Color,
    val belly: Color,
    val accent: Color,
    val size: Float,
    val pitch: Float,
    val rate: Float,
    val lines: List<String>
)

val SCARED_LINES = listOf("ياااه! عالٍ جداً!", "أنزلني من فضلك!", "ساعدوني!")
val YUM_LINES = listOf("لذيذ! شكراً!", "ممم، ما أطيبها!", "أريد المزيد!")
val DIZZY_LINES = listOf("أنا أدور!", "كل شيء يدور حولي!")

val SPECIES = listOf(
    Species(
        0, "بوبو",
        Color(0xFF8E7CFF), Color(0xFFC9BFFF), Color(0xFF6C58E0), Color(0xFFE9E4FF), Color(0xFFFFC857),
        1.0f, 1.5f, 1.05f,
        listOf("مرحباً! أنا بوبو", "هيهي، هذا يدغدغني!", "هل تريد أن تلعب معي؟", "أنا أحبك!", "ارفعني عالياً!")
    ),
    Species(
        1, "ميمي",
        Color(0xFFFFA45C), Color(0xFFFFD1A3), Color(0xFFE0782E), Color(0xFFFFF1DE), Color(0xFFFF9EB5),
        0.92f, 1.9f, 1.1f,
        listOf("ميو! أنا ميمي", "أحب الرقص كثيراً", "فرائي ناعم، أليس كذلك؟", "داعبني من فضلك", "هيا نلعب!")
    ),
    Species(
        2, "زغبول",
        Color(0xFF4FC3C9), Color(0xFF9BE8EC), Color(0xFF2A93A0), Color(0xFFE0FAFA), Color(0xFFFFF0C9),
        1.08f, 0.75f, 0.9f,
        listOf("مرحباً! أنا زغبول", "أنا جائع، أريد كعكة!", "هاهاها، أنا قوي!", "لا تتركني أسقط!", "أنت صديقي المفضل")
    )
)
