package com.example.feature.hub

enum class WallpaperCategory(val label: String) {
    ALL("All"),
    MAKKAH_MEDINA("Makkah & Medina"),
    MOSQUES("Mosques"),
    ARCHITECTURE("Architecture"),
    QURAN_ART("Qur'an & Art"),
    NIGHT_DESERT("Night & Desert")
}

data class IslamicWallpaperSpec(
    val id: String,
    val title: String,
    val subtitle: String,
    val category: WallpaperCategory,
    private val baseUrl: String,
    val isPexels: Boolean = false
) {
    /** Fast crisp vertical thumbnail for the browsing grid. */
    val thumbUrl: String
        get() = if (isPexels) {
            "$baseUrl?auto=compress&cs=tinysrgb&w=640"
        } else {
            "$baseUrl?auto=format&fit=crop&w=540&h=960&q=80"
        }

    /** Crisp 1080p full-screen preview image. */
    val previewUrl: String
        get() = if (isPexels) {
            "$baseUrl?auto=compress&cs=tinysrgb&w=1280"
        } else {
            "$baseUrl?auto=format&fit=crop&w=1080&h=1920&q=86"
        }

    /** Full 4K vertical wallpaper URL for saving to Photos and setting on device. */
    val ultraHdUrl: String
        get() = if (isPexels) {
            "$baseUrl?auto=compress&cs=tinysrgb&w=2160"
        } else {
            "$baseUrl?auto=format&fit=crop&w=2160&h=3840&q=92"
        }
}

object IslamicWallpaperCatalog {

    private const val U = "https://images.unsplash.com/"
    private const val P = "https://images.pexels.com/photos/"

    val all: List<IslamicWallpaperSpec> = listOf(
        // Makkah & Medina (14)
        IslamicWallpaperSpec("makkah_archway", "Makkah Archway", "Kaaba framed by marble arch", WallpaperCategory.MAKKAH_MEDINA, "${U}photo-1713239060784-e6ed820a0715"),
        IslamicWallpaperSpec("kaaba_tawaf", "Kaaba in Tawaf", "Sacred courtyard in Makkah", WallpaperCategory.MAKKAH_MEDINA, "${U}photo-1553755088-ef1973c7b4a1"),
        IslamicWallpaperSpec("kaaba_aerial", "Makkah Aerial View", "Masjid al-Haram from above", WallpaperCategory.MAKKAH_MEDINA, "${U}photo-1720482229376-d5574ffeb0c8"),
        IslamicWallpaperSpec("kaaba_night_glow", "Kaaba at Night", "Illuminated Masjid al-Haram", WallpaperCategory.MAKKAH_MEDINA, "${P}38789865/pexels-photo-38789865.jpeg", isPexels = true),
        IslamicWallpaperSpec("kaaba_daylight", "Sacred Gathering", "Pilgrims around the Kaaba", WallpaperCategory.MAKKAH_MEDINA, "${U}photo-1554794470-42d3cd193ecc"),
        IslamicWallpaperSpec("kaaba_skyline", "Makkah Skyline", "Kaaba & Abraj Al-Bait tower", WallpaperCategory.MAKKAH_MEDINA, "${U}photo-1627728734379-a5f8c099763e"),
        IslamicWallpaperSpec("kaaba_prayers", "Haram Prayers", "Devotion at Masjid al-Haram", WallpaperCategory.MAKKAH_MEDINA, "${P}35217561/pexels-photo-35217561.jpeg", isPexels = true),
        IslamicWallpaperSpec("nabawi_sunrise", "Masjid an-Nabawi", "Prophet's Mosque at sunrise", WallpaperCategory.MAKKAH_MEDINA, "${U}photo-1591604129939-f1efa4d9f7fa"),
        IslamicWallpaperSpec("nabawi_umbrellas", "Medina Courtyard", "White shading canopies in Medina", WallpaperCategory.MAKKAH_MEDINA, "${U}photo-1602769490455-36cf9734dbcb"),
        IslamicWallpaperSpec("nabawi_arch", "Prophet's Mosque", "Green Dome & arched colonnade", WallpaperCategory.MAKKAH_MEDINA, "${U}photo-1692977579997-948328cdb7d2"),
        IslamicWallpaperSpec("nabawi_minarets", "Medina Minarets", "Towers of Al-Masjid an-Nabawi", WallpaperCategory.MAKKAH_MEDINA, "${U}photo-1724191078796-8a997b989f43"),
        IslamicWallpaperSpec("nabawi_green_dome", "Green Dome Calm", "Serene Medina sky view", WallpaperCategory.MAKKAH_MEDINA, "${U}photo-1771171014547-009c84e541d0"),
        IslamicWallpaperSpec("nabawi_sky", "Medina Clear Sky", "Domes & minarets of an-Nabawi", WallpaperCategory.MAKKAH_MEDINA, "${U}photo-1711261817080-8f064416206c"),
        IslamicWallpaperSpec("nabawi_dusk", "Medina at Dusk", "Courtyard glow in twilight", WallpaperCategory.MAKKAH_MEDINA, "${U}photo-1797043962543-3c3c4786ac6d"),

        // Iconic Mosques (51)
        IslamicWallpaperSpec("sheikh_zayed_sunset", "Sheikh Zayed Mosque", "Abu Dhabi marble at sunset", WallpaperCategory.MOSQUES, "${U}photo-1512632578888-169bbbc64f33"),
        IslamicWallpaperSpec("sheikh_zayed_white", "Grand Marble Domes", "Sheikh Zayed courtyard glow", WallpaperCategory.MOSQUES, "${U}photo-1736421062379-743fc524ec37"),
        IslamicWallpaperSpec("dome_of_the_rock", "Dome of the Rock", "Golden dome in Jerusalem", WallpaperCategory.MOSQUES, "${U}photo-1614517453351-6c1522fc7a56"),
        IslamicWallpaperSpec("al_aqsa_jerusalem", "Al-Aqsa Sanctuary", "Morning view of Jerusalem", WallpaperCategory.MOSQUES, "${U}photo-1542317803-0fc679478393"),
        IslamicWallpaperSpec("blue_mosque_pink_sky", "Blue Mosque Sunset", "Sultan Ahmed in rose twilight", WallpaperCategory.MOSQUES, "${U}photo-1781877770810-df1c0d12a3a9"),
        IslamicWallpaperSpec("blue_mosque_dusk", "Blue Mosque Dusk", "Illuminated minarets & domes", WallpaperCategory.MOSQUES, "${U}photo-1781164442984-c17f499bd577"),
        IslamicWallpaperSpec("blue_mosque_trees", "Sultan Ahmed Park", "Blue Mosque framed by greenery", WallpaperCategory.MOSQUES, "${U}photo-1797953780052-71142a61c3f9"),
        IslamicWallpaperSpec("blue_mosque_silhouette", "Istanbul Twilight", "Sultan Ahmed silhouette at dusk", WallpaperCategory.MOSQUES, "${U}photo-1793582964073-665121213b5d"),
        IslamicWallpaperSpec("suleymaniye_night", "Suleymaniye Night", "Golden Ottoman glow in Istanbul", WallpaperCategory.MOSQUES, "${U}photo-1567712595315-545da0d341b2"),
        IslamicWallpaperSpec("suleymaniye_minaret", "Suleymaniye Minaret", "Illuminated spire at night", WallpaperCategory.MOSQUES, "${P}26654944/pexels-photo-26654944.jpeg", isPexels = true),
        IslamicWallpaperSpec("yeni_cami_gold", "New Mosque Golden", "Istanbul Yeni Cami at sunset", WallpaperCategory.MOSQUES, "${U}photo-1788344587543-88fa2676362d"),
        IslamicWallpaperSpec("istanbul_sunset_spire", "Minarets at Sunset", "Dramatic evening sky in Istanbul", WallpaperCategory.MOSQUES, "${U}photo-1775907896823-41b61f0b3e84"),
        IslamicWallpaperSpec("hagia_blue_view", "Historic Istanbul", "Hagia Sophia & Blue Mosque", WallpaperCategory.MOSQUES, "${U}photo-1634918919862-307ca183298b"),
        IslamicWallpaperSpec("hagia_sophia_dome", "Hagia Sophia Dome", "Grand domes & tall minarets", WallpaperCategory.MOSQUES, "${U}photo-1620836702739-e3f1f78d1c79"),
        IslamicWallpaperSpec("hagia_pathway", "Hagia Sophia Walk", "Evening path toward the domes", WallpaperCategory.MOSQUES, "${U}photo-1588320726840-1ba9c08d497a"),
        IslamicWallpaperSpec("hagia_square", "Sultanahmet Square", "Historic Istanbul facade", WallpaperCategory.MOSQUES, "${U}photo-1797064862647-c2ec72b87cd4"),
        IslamicWallpaperSpec("hassan_ii_ocean", "Hassan II Mosque", "Casablanca sanctuary by the sea", WallpaperCategory.MOSQUES, "${U}photo-1775768361587-0159241aa75f"),
        IslamicWallpaperSpec("koutoubia_dusk", "Koutoubia Minaret", "Marrakech silhouette at twilight", WallpaperCategory.MOSQUES, "${U}photo-1770970389629-86cac3ef3e12"),
        IslamicWallpaperSpec("badshahi_lahore", "Badshahi Mosque", "Mughal sandstone arches, Lahore", WallpaperCategory.MOSQUES, "${U}photo-1603491656337-3b491147917c"),
        IslamicWallpaperSpec("badshahi_red_walls", "Badshahi Grandeur", "White domes & carved stone", WallpaperCategory.MOSQUES, "${U}photo-1792332446539-9aac334f794c"),
        IslamicWallpaperSpec("badshahi_reflection", "Lahore Reflection", "Badshahi mirrored in still water", WallpaperCategory.MOSQUES, "${U}photo-1594455615933-c19828af39b8"),
        IslamicWallpaperSpec("cairo_rifai", "Cairo Twin Mosques", "Sultan Hassan & Al-Rifai", WallpaperCategory.MOSQUES, "${U}photo-1572252009286-268acec5ca0a"),
        IslamicWallpaperSpec("nasir_al_mulk", "Pink Mosque Light", "Stained glass glow in Shiraz", WallpaperCategory.MOSQUES, "${U}photo-1527126887308-6cdf83c7d844"),
        IslamicWallpaperSpec("shah_alam_mosque", "Blue Dome Sanctuary", "Shah Alam mosque, Malaysia", WallpaperCategory.MOSQUES, "${U}photo-1519817650390-64a93db51149"),
        IslamicWallpaperSpec("masjid_wilayah", "Masjid Wilayah", "Kuala Lumpur grand courtyard", WallpaperCategory.MOSQUES, "${U}photo-1730474688547-4e58213223c4"),
        IslamicWallpaperSpec("masjid_sultan_sg", "Masjid Sultan", "Golden dome in Singapore", WallpaperCategory.MOSQUES, "${U}photo-1742843464182-d58d8a6a74a2"),
        IslamicWallpaperSpec("masjid_sultan_muscat_st", "Sultan Mosque Street", "Golden dome on Muscat Street", WallpaperCategory.MOSQUES, "${U}photo-1686498212236-35ddeb0d91a8"),
        IslamicWallpaperSpec("masjid_sultan_palms", "Palm-Lined Mosque", "Singapore heritage sanctuary", WallpaperCategory.MOSQUES, "${U}photo-1542115222561-1c49a2be1d70"),
        IslamicWallpaperSpec("masjid_sultan_archway", "Sultan Mosque Arch", "Golden dome through archway", WallpaperCategory.MOSQUES, "${U}photo-1702085241329-2525b7b71cef"),
        IslamicWallpaperSpec("faisal_mosque_night", "Faisal Mosque Night", "Islamabad sanctuary illuminated", WallpaperCategory.MOSQUES, "${U}photo-1635016288720-c52507b9a717"),
        IslamicWallpaperSpec("faisal_mosque_mountains", "Faisal Mosque Peaks", "Margalla Hills backdrop", WallpaperCategory.MOSQUES, "${U}photo-1771738841075-b15858b4b1bb"),
        IslamicWallpaperSpec("sultan_qaboos_muscat", "Sultan Qaboos Mosque", "Grand courtyard in Muscat, Oman", WallpaperCategory.MOSQUES, "${U}photo-1597734187998-e1931acfe2ed"),
        IslamicWallpaperSpec("hassan_ii_blue_sky", "Hassan II Clear Sky", "Iconic minaret in Casablanca", WallpaperCategory.MOSQUES, "${U}photo-1775259332414-45bc6b2e5c4b"),
        IslamicWallpaperSpec("jama_masjid_delhi", "Jama Masjid Delhi", "Mughal courtyard & domes", WallpaperCategory.MOSQUES, "${U}photo-1522508184674-8efa5ca1f12e"),
        IslamicWallpaperSpec("isfahan_shah_mosque", "Shah Mosque Isfahan", "Turquoise dome reflected in water", WallpaperCategory.MOSQUES, "${U}photo-1675842644229-5b1c78058757"),
        IslamicWallpaperSpec("ortakoy_bosphorus", "Ortakoy on Bosphorus", "Istanbul waterfront sanctuary", WallpaperCategory.MOSQUES, "${U}photo-1759347171702-e9cae049bc01"),
        IslamicWallpaperSpec("ortakoy_bridge", "Ortakoy & Bridge", "Bosphorus twilight architecture", WallpaperCategory.MOSQUES, "${U}photo-1783990901657-afe108d18ac6"),
        IslamicWallpaperSpec("suleymaniye_sunset_clouds", "Suleymaniye Clouds", "Ottoman domes under sunset sky", WallpaperCategory.MOSQUES, "${U}photo-1794078186276-3976de508b00"),
        IslamicWallpaperSpec("suleymaniye_golden_horn", "Golden Horn Skyline", "Suleymaniye over Istanbul water", WallpaperCategory.MOSQUES, "${U}photo-1789313946195-99c15b5c3374"),
        IslamicWallpaperSpec("suleymaniye_dome_detail", "Ottoman Dome Crest", "Central dome & slender spires", WallpaperCategory.MOSQUES, "${U}photo-1789111211937-011c95fd7ac4"),
        IslamicWallpaperSpec("suleymaniye_winter", "Suleymaniye Winter", "Calm cool-toned Ottoman spires", WallpaperCategory.MOSQUES, "${U}photo-1793438947232-e15a659fdfaf"),
        IslamicWallpaperSpec("suleymaniye_golden_hour", "Istanbul Golden Hour", "Sunlit road toward Suleymaniye", WallpaperCategory.MOSQUES, "${U}photo-1611403907572-6040dcce1328"),
        IslamicWallpaperSpec("dome_rock_night", "Jerusalem at Night", "Dome of the Rock glowing softly", WallpaperCategory.MOSQUES, "${U}photo-1542743408-5fdf746fd87d"),
        IslamicWallpaperSpec("wazir_khan_arch", "Wazir Khan Arch", "Tilework sanctuary in Lahore", WallpaperCategory.MOSQUES, "${U}photo-1653248388588-208e466ec0b0"),
        IslamicWallpaperSpec("wazir_khan_minaret", "Wazir Khan Minaret", "Silhouette at golden hour", WallpaperCategory.MOSQUES, "${U}photo-1669239466911-4290e5c9a3c7"),
        IslamicWallpaperSpec("wazir_khan_courtyard", "Wazir Khan Facade", "Mughal frescoes & brick domes", WallpaperCategory.MOSQUES, "${U}photo-1606672972031-79e99438f6d4"),
        IslamicWallpaperSpec("sheikh_zayed_blue_sky", "Abu Dhabi Marble Sky", "White domes under cobalt sky", WallpaperCategory.MOSQUES, "${U}photo-1574285779936-2ba0db5deb10"),
        IslamicWallpaperSpec("sheikh_zayed_finials", "Golden Finials", "Sheikh Zayed domes close-up", WallpaperCategory.MOSQUES, "${U}photo-1711954304023-a1719a1696a8"),
        IslamicWallpaperSpec("nasir_al_mulk_stained", "Stained Glass Carpets", "Morning light in Shiraz mosque", WallpaperCategory.MOSQUES, "${U}photo-1632218280088-b5bfd400477e"),
        IslamicWallpaperSpec("koutoubia_sky", "Koutoubia Tower", "Marrakech minaret in sunlight", WallpaperCategory.MOSQUES, "${U}photo-1640263408299-8972236d0590"),
        IslamicWallpaperSpec("koutoubia_atlas", "Koutoubia & Atlas", "Minaret with snowy peaks behind", WallpaperCategory.MOSQUES, "${U}photo-1597212618440-806262de4f6b"),

        // Architecture (13)
        IslamicWallpaperSpec("alhambra_courtyard", "Alhambra Palace", "Granada Andalusian courtyard", WallpaperCategory.ARCHITECTURE, "${U}photo-1770288361252-df2f7e6e3069"),
        IslamicWallpaperSpec("alhambra_stucco", "Nasrid Arches", "Carved plasterwork in Granada", WallpaperCategory.ARCHITECTURE, "${U}photo-1760421406449-fb2cbd2a5460"),
        IslamicWallpaperSpec("white_courtyard", "White Sanctuary", "Clean marble courtyard & spires", WallpaperCategory.ARCHITECTURE, "${U}photo-1788022911553-f9f2c595cba9"),
        IslamicWallpaperSpec("brick_dome_arch", "Heritage Archway", "Traditional brick dome entrance", WallpaperCategory.ARCHITECTURE, "${U}photo-1729625466383-acaef216e00d"),
        IslamicWallpaperSpec("taj_sunset_arch", "Agra Marble Dawn", "Symmetry at golden hour", WallpaperCategory.ARCHITECTURE, "${U}photo-1587135941948-670b381f08ce"),
        IslamicWallpaperSpec("taj_red_mosque", "Agra Sandstone Mosque", "Red stone mosque arches", WallpaperCategory.ARCHITECTURE, "${U}photo-1786362412870-551530dfc046"),
        IslamicWallpaperSpec("agra_mausoleum_heritage", "Mughal Symmetry", "Timeless white marble heritage", WallpaperCategory.ARCHITECTURE, "${U}photo-1609947017136-9daf32a5eb16"),
        IslamicWallpaperSpec("mosque_arch_warm", "Warm Arch Light", "Quiet sunlit Islamic colonnade", WallpaperCategory.ARCHITECTURE, "${U}photo-1519834089823-08a494ba5a12"),
        IslamicWallpaperSpec("registan_samarkand_night", "Registan Samarkand", "Silk Road domes lit at night", WallpaperCategory.ARCHITECTURE, "${U}photo-1792201672787-ab82d47a1ffe"),
        IslamicWallpaperSpec("cordoba_mezquita_arches", "Cordoba Mezquita", "Iconic red & white double arches", WallpaperCategory.ARCHITECTURE, "${U}photo-1572127803552-213cabfeefe6"),
        IslamicWallpaperSpec("marrakech_light", "Medina Shadows", "Sunlit Moroccan archway", WallpaperCategory.ARCHITECTURE, "${U}photo-1732832133237-d947499e75d2"),
        IslamicWallpaperSpec("moroccan_zellige", "Moroccan Tilework", "Geometric ceramic craftsmanship", WallpaperCategory.ARCHITECTURE, "${U}photo-1762380371792-9a94903663ca"),
        IslamicWallpaperSpec("chefchaouen_arch", "Blue City Arch", "Calm Moroccan stone doorway", WallpaperCategory.ARCHITECTURE, "${U}photo-1516522093072-9828a89bdde4"),

        // Qur'an & Art (10)
        IslamicWallpaperSpec("islamic_pattern_gold", "Sacred Geometry", "Minimal Islamic architectural craft", WallpaperCategory.QURAN_ART, "${U}photo-1542810634-71277d95dcbb"),
        IslamicWallpaperSpec("quran_rehal_open", "Open Mushaf", "Ornate Qur'an on wooden rehal", WallpaperCategory.QURAN_ART, "${U}photo-1792317917359-651cf84b0bc6"),
        IslamicWallpaperSpec("quran_tasbih_light", "Qur'an & Tasbih", "Quiet reflection by warm light", WallpaperCategory.QURAN_ART, "${U}photo-1740213223401-f64e812a7cb6"),
        IslamicWallpaperSpec("quran_serene_1", "Sacred Pages", "Peaceful Qur'an recitation", WallpaperCategory.QURAN_ART, "${U}photo-1542816417-0983c9c9ad53"),
        IslamicWallpaperSpec("quran_serene_2", "Illuminated Ayahs", "Arabic script in soft focus", WallpaperCategory.QURAN_ART, "${U}photo-1584286595398-a59f21d313f5"),
        IslamicWallpaperSpec("quran_serene_3", "Morning Recitation", "Calm sunlight on the Mushaf", WallpaperCategory.QURAN_ART, "${U}photo-1585036156171-384164a8c675"),
        IslamicWallpaperSpec("quran_serene_4", "Book of Guidance", "Minimalist Qur'an composition", WallpaperCategory.QURAN_ART, "${U}photo-1609599006353-e629aaabfeae"),
        IslamicWallpaperSpec("lantern_amber_fanous", "Amber Fanous", "Traditional Ramadan lantern", WallpaperCategory.QURAN_ART, "${P}11711998/pexels-photo-11711998.jpeg", isPexels = true),
        IslamicWallpaperSpec("lantern_brass_glow", "Brass Lantern", "Warm filigree lantern glow", WallpaperCategory.QURAN_ART, "${P}9640058/pexels-photo-9640058.jpeg", isPexels = true),
        IslamicWallpaperSpec("ramadan_still_life", "Ramadan Stillness", "Lantern, crescent & serenity", WallpaperCategory.QURAN_ART, "${P}7956566/pexels-photo-7956566.jpeg", isPexels = true),

        // Night & Desert (4)
        IslamicWallpaperSpec("crescent_peaks", "Crescent Night", "New moon above mountain ridge", WallpaperCategory.NIGHT_DESERT, "${U}photo-1514897575457-c4db467cf78e"),
        IslamicWallpaperSpec("sahara_golden_sunset", "Sahara Dusk", "Golden dunes at twilight", WallpaperCategory.NIGHT_DESERT, "${U}photo-1486314030120-d5ab85fe58cd"),
        IslamicWallpaperSpec("arabian_night_dunes", "Arabian Desert Night", "Quiet dunes beneath the stars", WallpaperCategory.NIGHT_DESERT, "${U}photo-1554110397-9bac083977c6"),
        IslamicWallpaperSpec("wadi_rum_twilight", "Wadi Rum Horizon", "Deep twilight over desert sands", WallpaperCategory.NIGHT_DESERT, "${U}photo-1612892483236-52d32a0e0ac1")
    )
}
