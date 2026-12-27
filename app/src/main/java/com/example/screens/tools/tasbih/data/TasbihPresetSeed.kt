package com.example.screens.tools.tasbih.data

import androidx.sqlite.db.SupportSQLiteDatabase

/**
 * Single source of truth for the built-in Tasbih preset seed data.
 *
 * Review or edit Arabic text, pronunciation (transliteration), translation,
 * and default target counts here.
 *
 * Seeding uses INSERT OR IGNORE so repeated runs never create duplicates
 * and never overwrite user edits or favorite states.
 */
object TasbihPresetSeed {

    data class PresetDefinition(
        val id: String,
        val name: String,
        val arabicText: String,
        val pronunciation: String,
        val translation: String,
        val description: String? = null,
        val targetCount: Int
    )

    val presets: List<PresetDefinition> = listOf(
        PresetDefinition(
            id = "preset_subhanallah",
            name = "SubhanAllah",
            arabicText = "سُبْحَانَ اللَّهِ",
            pronunciation = "SubhanAllah",
            translation = "Glory be to Allah",
            description = null,
            targetCount = 33
        ),
        PresetDefinition(
            id = "preset_alhamdulillah",
            name = "Alhamdulillah",
            arabicText = "الْحَمْدُ لِلَّهِ",
            pronunciation = "Alhamdulillah",
            translation = "All praise is due to Allah",
            description = null,
            targetCount = 33
        ),
        PresetDefinition(
            id = "preset_allahu_akbar",
            name = "Allahu Akbar",
            arabicText = "اللَّهُ أَكْبَرُ",
            pronunciation = "Allahu Akbar",
            translation = "Allah is the Greatest",
            description = null,
            targetCount = 33
        ),
        PresetDefinition(
            id = "preset_la_ilaha_illallah",
            name = "La ilaha illallah",
            arabicText = "لَا إِلَٰهَ إِلَّا اللَّهُ",
            pronunciation = "La ilaha illallah",
            translation = "There is no deity worthy of worship except Allah",
            description = null,
            targetCount = 100
        ),
        PresetDefinition(
            id = "preset_astaghfirullah",
            name = "Astaghfirullah",
            arabicText = "أَسْتَغْفِرُ اللَّهَ",
            pronunciation = "Astaghfirullah",
            translation = "I seek forgiveness from Allah",
            description = null,
            targetCount = 100
        ),
        PresetDefinition(
            id = "preset_subhanallahi_wa_bihamdihi",
            name = "SubhanAllahi wa bihamdihi",
            arabicText = "سُبْحَانَ اللَّهِ وَبِحَمْدِهِ",
            pronunciation = "SubhanAllahi wa bihamdihi",
            translation = "Glory be to Allah and praise Him",
            description = null,
            targetCount = 100
        ),
        PresetDefinition(
            id = "preset_la_hawla",
            name = "La hawla wa la quwwata illa billah",
            arabicText = "لَا حَوْلَ وَلَا قُوَّةَ إِلَّا بِاللَّهِ",
            pronunciation = "La hawla wa la quwwata illa billah",
            translation = "There is no power nor strength except through Allah",
            description = null,
            targetCount = 100
        ),
        PresetDefinition(
            id = "preset_durood",
            name = "Durood",
            arabicText = "اللَّهُمَّ صَلِّ عَلَىٰ مُحَمَّدٍ",
            pronunciation = "Allahumma salli 'ala Muhammad",
            translation = "O Allah, send peace and blessings upon Muhammad",
            description = null,
            targetCount = 100
        )
    )

    fun toEntities(nowMillis: Long): List<TasbihEntity> = presets.map { preset ->
        TasbihEntity(
            id = preset.id,
            name = preset.name,
            arabicText = preset.arabicText,
            pronunciation = preset.pronunciation,
            translation = preset.translation,
            description = preset.description,
            targetCount = preset.targetCount,
            isCustom = false,
            isFavorite = false,
            isPreset = true,
            defaultName = preset.name,
            defaultArabicText = preset.arabicText,
            defaultPronunciation = preset.pronunciation,
            defaultTranslation = preset.translation,
            defaultDescription = preset.description,
            defaultTargetCount = preset.targetCount,
            createdAt = nowMillis,
            updatedAt = nowMillis
        )
    }

    /**
     * Inserts preset rows directly via SQLite using bound parameters so Arabic diacritics
     * and apostrophes are stored safely without string-escaping issues.
     * Uses INSERT OR IGNORE to prevent duplicates and preserve user changes.
     */
    fun seedSql(db: SupportSQLiteDatabase, nowMillis: Long = System.currentTimeMillis()) {
        val sql = """
            INSERT OR IGNORE INTO `tasbih_items` (
                `id`, `name`, `arabicText`, `pronunciation`, `translation`, `description`, `targetCount`,
                `isCustom`, `isFavorite`, `isPreset`,
                `defaultName`, `defaultArabicText`, `defaultPronunciation`, `defaultTranslation`,
                `defaultDescription`, `defaultTargetCount`,
                `createdAt`, `updatedAt`
            ) VALUES (?, ?, ?, ?, ?, ?, ?, 0, 0, 1, ?, ?, ?, ?, ?, ?, ?, ?)
        """.trimIndent()

        presets.forEach { preset ->
            db.execSQL(
                sql,
                arrayOf<Any?>(
                    preset.id,
                    preset.name,
                    preset.arabicText,
                    preset.pronunciation,
                    preset.translation,
                    preset.description,
                    preset.targetCount,
                    preset.name,
                    preset.arabicText,
                    preset.pronunciation,
                    preset.translation,
                    preset.description,
                    preset.targetCount,
                    nowMillis,
                    nowMillis
                )
            )
        }
    }
}
