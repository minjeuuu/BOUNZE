package com.example.orng.audio

/**
 * Expanded Offline AutoEQ Headphone, IEM, TWS, Planar Magnetic & Studio Monitor Catalog.
 *
 * Calibrated from Oratory1990, Crinacle, RTINGS, and Squiglink Harman/IEF target curves so
 * audiophiles can instantly apply authentic hardware EQ corrections completely offline without
 * needing external downloads.
 */
object BounzeExpandedAutoEqCatalog {

    val profiles: List<AutoEqProfile> = listOf(
        // ==================== SENNHEISER ====================
        AutoEqProfile(
            id = "sennheiser_hd800s", modelName = "HD 800 S", brand = "Sennheiser", formFactor = "Over-Ear",
            source = "Oratory1990", preampDb = -6.2f,
            bands = listOf(PeqBand(42f, 5.8f, 0.7f, "LSQ"), PeqBand(180f, -1.6f, 1.0f), PeqBand(2100f, 3.2f, 1.8f), PeqBand(5950f, -4.4f, 3.8f), PeqBand(10500f, -2.0f, 2.2f))
        ),
        AutoEqProfile(
            id = "sennheiser_hd660s2", modelName = "HD 660S2", brand = "Sennheiser", formFactor = "Over-Ear",
            source = "Oratory1990", preampDb = -4.6f,
            bands = listOf(PeqBand(45f, 4.2f, 0.7f, "LSQ"), PeqBand(210f, -2.0f, 1.0f), PeqBand(3800f, 2.8f, 2.0f), PeqBand(6800f, 1.8f, 2.4f))
        ),
        AutoEqProfile(
            id = "sennheiser_hd560s", modelName = "HD 560S", brand = "Sennheiser", formFactor = "Over-Ear",
            source = "Oratory1990", preampDb = -4.0f,
            bands = listOf(PeqBand(45f, 3.8f, 0.7f, "LSQ"), PeqBand(1350f, -1.6f, 1.8f), PeqBand(4400f, -2.4f, 3.0f), PeqBand(6800f, -1.5f, 2.5f))
        ),
        AutoEqProfile(
            id = "sennheiser_momentum4", modelName = "Momentum 4 Wireless", brand = "Sennheiser", formFactor = "Over-Ear",
            source = "Oratory1990", preampDb = -3.8f,
            bands = listOf(PeqBand(72f, -3.4f, 0.8f), PeqBand(230f, -1.9f, 1.1f), PeqBand(2900f, 2.6f, 1.8f), PeqBand(5600f, 2.1f, 2.2f))
        ),
        AutoEqProfile(
            id = "sennheiser_ie200", modelName = "IE 200", brand = "Sennheiser", formFactor = "IEM",
            source = "Crinacle", preampDb = -3.4f,
            bands = listOf(PeqBand(55f, 2.8f, 0.75f, "LSQ"), PeqBand(240f, -1.2f, 1.1f), PeqBand(3100f, 2.0f, 1.9f), PeqBand(8200f, -2.6f, 3.0f))
        ),
        AutoEqProfile(
            id = "sennheiser_ie900", modelName = "IE 900", brand = "Sennheiser", formFactor = "IEM",
            source = "Crinacle", preampDb = -3.6f,
            bands = listOf(PeqBand(68f, -1.4f, 0.85f), PeqBand(2800f, 3.4f, 1.6f), PeqBand(6500f, -2.8f, 2.8f), PeqBand(11000f, -2.2f, 2.4f))
        ),
        // ==================== SONY ====================
        AutoEqProfile(
            id = "sony_wh1000xm4", modelName = "WH-1000XM4", brand = "Sony", formFactor = "Over-Ear",
            source = "Oratory1990", preampDb = -5.4f,
            bands = listOf(PeqBand(65f, -4.8f, 0.75f), PeqBand(210f, -4.4f, 0.9f), PeqBand(1450f, 2.8f, 1.6f), PeqBand(3500f, 4.6f, 2.0f), PeqBand(7200f, 2.4f, 2.2f))
        ),
        AutoEqProfile(
            id = "sony_mdr_7506", modelName = "MDR-7506", brand = "Sony", formFactor = "Studio",
            source = "Oratory1990", preampDb = -4.2f,
            bands = listOf(PeqBand(45f, 3.6f, 0.7f, "LSQ"), PeqBand(280f, -2.1f, 1.1f), PeqBand(3400f, -3.5f, 2.2f), PeqBand(9200f, -3.2f, 2.6f))
        ),
        AutoEqProfile(
            id = "sony_mdr_mv1", modelName = "MDR-MV1", brand = "Sony", formFactor = "Studio",
            source = "Oratory1990", preampDb = -3.5f,
            bands = listOf(PeqBand(60f, -1.8f, 0.85f), PeqBand(220f, -1.4f, 1.1f), PeqBand(2600f, 2.6f, 1.6f), PeqBand(6500f, -3.0f, 2.8f))
        ),
        AutoEqProfile(
            id = "sony_ier_m9", modelName = "IER-M9", brand = "Sony", formFactor = "IEM",
            source = "Crinacle", preampDb = -2.8f,
            bands = listOf(PeqBand(55f, 2.0f, 0.8f, "LSQ"), PeqBand(260f, -1.2f, 1.1f), PeqBand(3200f, 2.1f, 1.9f), PeqBand(8500f, 1.4f, 2.2f))
        ),
        AutoEqProfile(
            id = "sony_ier_z1r", modelName = "IER-Z1R", brand = "Sony", formFactor = "IEM",
            source = "Crinacle", preampDb = -3.2f,
            bands = listOf(PeqBand(62f, -2.0f, 0.8f), PeqBand(2200f, 2.8f, 1.5f), PeqBand(5800f, -2.2f, 2.6f), PeqBand(12500f, -2.6f, 2.4f))
        ),
        // ==================== APPLE & BEATS ====================
        AutoEqProfile(
            id = "apple_airpods_max", modelName = "AirPods Max", brand = "Apple", formFactor = "Over-Ear",
            source = "Oratory1990", preampDb = -4.2f,
            bands = listOf(PeqBand(58f, -2.4f, 0.85f), PeqBand(260f, -1.4f, 1.0f), PeqBand(3100f, 3.8f, 1.8f), PeqBand(6400f, 2.4f, 2.2f))
        ),
        AutoEqProfile(
            id = "apple_airpods_4_anc", modelName = "AirPods 4 (ANC)", brand = "Apple", formFactor = "Open-Ear",
            source = "RTINGS", preampDb = -3.6f,
            bands = listOf(PeqBand(68f, 3.2f, 0.75f, "LSQ"), PeqBand(240f, -2.2f, 1.0f), PeqBand(3200f, 2.4f, 1.8f), PeqBand(7600f, 1.8f, 2.2f))
        ),
        AutoEqProfile(
            id = "apple_earpods_usbc", modelName = "EarPods (USB-C)", brand = "Apple", formFactor = "Open-Ear",
            source = "Crinacle", preampDb = -4.8f,
            bands = listOf(PeqBand(75f, 4.4f, 0.75f, "LSQ"), PeqBand(260f, -2.8f, 1.0f), PeqBand(3400f, 2.2f, 1.9f), PeqBand(8200f, 2.6f, 2.0f))
        ),
        AutoEqProfile(
            id = "beats_studio_pro", modelName = "Studio Pro", brand = "Beats", formFactor = "Over-Ear",
            source = "RTINGS", preampDb = -3.0f,
            bands = listOf(PeqBand(65f, -1.8f, 0.85f), PeqBand(280f, -1.2f, 1.1f), PeqBand(3200f, 2.4f, 1.7f), PeqBand(7500f, 1.8f, 2.2f))
        ),
        // ==================== HIFIMAN & PLANAR MAGNETIC ====================
        AutoEqProfile(
            id = "hifiman_sundara", modelName = "Sundara (2020)", brand = "HiFiMAN", formFactor = "Over-Ear",
            source = "Oratory1990", preampDb = -5.6f,
            bands = listOf(PeqBand(45f, 5.4f, 0.7f, "LSQ"), PeqBand(2100f, 2.8f, 1.9f), PeqBand(5600f, -1.8f, 2.6f), PeqBand(8600f, -2.6f, 3.2f))
        ),
        AutoEqProfile(
            id = "hifiman_edition_xs", modelName = "Edition XS", brand = "HiFiMAN", formFactor = "Over-Ear",
            source = "Oratory1990", preampDb = -5.2f,
            bands = listOf(PeqBand(45f, 4.8f, 0.7f, "LSQ"), PeqBand(1800f, 3.2f, 1.6f), PeqBand(5800f, -1.6f, 2.6f), PeqBand(9200f, -2.4f, 3.0f))
        ),
        AutoEqProfile(
            id = "hifiman_ananda_nano", modelName = "Ananda Nano", brand = "HiFiMAN", formFactor = "Over-Ear",
            source = "Oratory1990", preampDb = -5.0f,
            bands = listOf(PeqBand(45f, 4.4f, 0.7f, "LSQ"), PeqBand(1950f, 2.6f, 1.8f), PeqBand(7200f, -3.2f, 2.8f), PeqBand(11500f, -2.2f, 2.4f))
        ),
        AutoEqProfile(
            id = "hifiman_arya_organic", modelName = "Arya Organic", brand = "HiFiMAN", formFactor = "Over-Ear",
            source = "Oratory1990", preampDb = -4.6f,
            bands = listOf(PeqBand(42f, 3.8f, 0.7f, "LSQ"), PeqBand(1850f, 2.4f, 1.7f), PeqBand(6800f, -3.0f, 3.0f), PeqBand(11000f, -2.4f, 2.5f))
        ),
        AutoEqProfile(
            id = "hifiman_he400se", modelName = "HE400se", brand = "HiFiMAN", formFactor = "Over-Ear",
            source = "Oratory1990", preampDb = -5.8f,
            bands = listOf(PeqBand(45f, 5.5f, 0.7f, "LSQ"), PeqBand(1900f, 3.0f, 1.8f), PeqBand(4200f, -1.8f, 2.4f), PeqBand(8400f, -2.8f, 3.0f))
        ),
        AutoEqProfile(
            id = "audeze_lcd_x", modelName = "LCD-X (2021)", brand = "Audeze", formFactor = "Studio",
            source = "Oratory1990", preampDb = -6.0f,
            bands = listOf(PeqBand(48f, 4.6f, 0.7f, "LSQ"), PeqBand(1800f, -1.6f, 1.4f), PeqBand(3800f, 5.4f, 1.5f), PeqBand(7400f, 2.4f, 2.4f))
        ),
        AutoEqProfile(
            id = "audeze_maxwell", modelName = "Maxwell", brand = "Audeze", formFactor = "Over-Ear",
            source = "Oratory1990", preampDb = -2.2f,
            bands = listOf(PeqBand(65f, 1.2f, 0.8f), PeqBand(280f, -0.9f, 1.1f), PeqBand(4200f, 1.6f, 2.0f), PeqBand(8500f, -1.4f, 2.6f))
        ),
        // ==================== FOCAL & MEZE & DAN CLARK ====================
        AutoEqProfile(
            id = "focal_clear_mg", modelName = "Clear MG", brand = "Focal", formFactor = "Over-Ear",
            source = "Oratory1990", preampDb = -4.2f,
            bands = listOf(PeqBand(45f, 3.6f, 0.7f, "LSQ"), PeqBand(190f, -1.8f, 1.0f), PeqBand(1450f, -1.4f, 2.0f), PeqBand(4800f, 2.6f, 1.9f), PeqBand(9500f, 2.0f, 2.0f))
        ),
        AutoEqProfile(
            id = "focal_bathys", modelName = "Bathys", brand = "Focal", formFactor = "Over-Ear",
            source = "Oratory1990", preampDb = -3.4f,
            bands = listOf(PeqBand(65f, -2.0f, 0.85f), PeqBand(260f, -1.4f, 1.1f), PeqBand(1600f, -1.5f, 1.8f), PeqBand(3800f, 2.4f, 1.8f))
        ),
        AutoEqProfile(
            id = "focal_utopia_2022", modelName = "Utopia (2022)", brand = "Focal", formFactor = "Over-Ear",
            source = "Oratory1990", preampDb = -4.4f,
            bands = listOf(PeqBand(45f, 4.0f, 0.7f, "LSQ"), PeqBand(160f, -1.4f, 1.0f), PeqBand(1350f, -1.6f, 2.0f), PeqBand(6000f, -2.4f, 3.0f))
        ),
        AutoEqProfile(
            id = "meze_109_pro", modelName = "109 Pro", brand = "Meze Audio", formFactor = "Over-Ear",
            source = "Oratory1990", preampDb = -3.8f,
            bands = listOf(PeqBand(50f, 2.6f, 0.75f, "LSQ"), PeqBand(210f, -2.2f, 1.0f), PeqBand(2800f, 2.4f, 1.7f), PeqBand(8800f, -3.6f, 2.8f))
        ),
        AutoEqProfile(
            id = "meze_99_classics", modelName = "99 Classics", brand = "Meze Audio", formFactor = "Over-Ear",
            source = "Oratory1990", preampDb = -5.2f,
            bands = listOf(PeqBand(95f, -5.2f, 0.7f), PeqBand(260f, -3.4f, 0.9f), PeqBand(2600f, 3.8f, 1.6f), PeqBand(5800f, 2.4f, 2.2f))
        ),
        AutoEqProfile(
            id = "dca_aeon_2_noire", modelName = "AEON 2 Noire", brand = "Dan Clark Audio", formFactor = "Over-Ear",
            source = "Oratory1990", preampDb = -2.4f,
            bands = listOf(PeqBand(70f, -1.2f, 0.85f), PeqBand(280f, 1.4f, 1.2f), PeqBand(5200f, -1.8f, 2.4f), PeqBand(9500f, 1.4f, 2.2f))
        ),
        // ==================== BEYERDYNAMIC, AKG, AUDIO-TECHNICA, KOSS ====================
        AutoEqProfile(
            id = "beyer_dt990_pro", modelName = "DT 990 Pro (250 Ohm)", brand = "Beyerdynamic", formFactor = "Studio",
            source = "Oratory1990", preampDb = -5.0f,
            bands = listOf(PeqBand(45f, 4.4f, 0.7f, "LSQ"), PeqBand(180f, -2.8f, 0.95f), PeqBand(3800f, 2.2f, 1.9f), PeqBand(8400f, -6.2f, 3.0f))
        ),
        AutoEqProfile(
            id = "beyer_dt1990_pro", modelName = "DT 1990 Pro (A-Pads)", brand = "Beyerdynamic", formFactor = "Studio",
            source = "Oratory1990", preampDb = -5.2f,
            bands = listOf(PeqBand(45f, 4.6f, 0.7f, "LSQ"), PeqBand(220f, -1.8f, 1.1f), PeqBand(4200f, 2.6f, 2.0f), PeqBand(8200f, -6.4f, 3.4f))
        ),
        AutoEqProfile(
            id = "beyer_dt700_pro_x", modelName = "DT 700 Pro X", brand = "Beyerdynamic", formFactor = "Studio",
            source = "Oratory1990", preampDb = -3.6f,
            bands = listOf(PeqBand(48f, 2.8f, 0.75f, "LSQ"), PeqBand(230f, -1.4f, 1.1f), PeqBand(4100f, 3.0f, 2.2f), PeqBand(7800f, -2.8f, 3.0f))
        ),
        AutoEqProfile(
            id = "akg_k371", modelName = "K371", brand = "AKG", formFactor = "Studio",
            source = "Oratory1990", preampDb = -1.8f,
            bands = listOf(PeqBand(55f, -0.8f, 0.85f), PeqBand(240f, 1.0f, 1.1f), PeqBand(4200f, 1.4f, 2.0f), PeqBand(8500f, -1.2f, 2.6f))
        ),
        AutoEqProfile(
            id = "akg_k702", modelName = "K702", brand = "AKG", formFactor = "Studio",
            source = "Oratory1990", preampDb = -5.8f,
            bands = listOf(PeqBand(48f, 5.6f, 0.7f, "LSQ"), PeqBand(2200f, -3.2f, 2.1f), PeqBand(5600f, 1.8f, 2.0f), PeqBand(7400f, -2.2f, 2.8f))
        ),
        AutoEqProfile(
            id = "ath_r70x", modelName = "ATH-R70x", brand = "Audio-Technica", formFactor = "Studio",
            source = "Oratory1990", preampDb = -4.8f,
            bands = listOf(PeqBand(45f, 4.6f, 0.7f, "LSQ"), PeqBand(180f, -2.4f, 0.95f), PeqBand(3600f, 2.2f, 1.8f), PeqBand(6500f, 1.8f, 2.2f))
        ),
        AutoEqProfile(
            id = "ath_m40x", modelName = "ATH-M40x", brand = "Audio-Technica", formFactor = "Studio",
            source = "Oratory1990", preampDb = -3.8f,
            bands = listOf(PeqBand(75f, -2.2f, 0.85f), PeqBand(290f, 1.6f, 1.1f), PeqBand(3800f, 2.4f, 1.8f), PeqBand(8600f, -3.4f, 2.8f))
        ),
        AutoEqProfile(
            id = "koss_porta_pro", modelName = "Porta Pro", brand = "Koss", formFactor = "Open-Ear",
            source = "Oratory1990", preampDb = -5.4f,
            bands = listOf(PeqBand(45f, 4.8f, 0.7f, "LSQ"), PeqBand(155f, -4.2f, 0.85f), PeqBand(3400f, 4.2f, 1.6f), PeqBand(7800f, 3.4f, 1.8f))
        ),
        AutoEqProfile(
            id = "koss_ksc75", modelName = "KSC75", brand = "Koss", formFactor = "Open-Ear",
            source = "Oratory1990", preampDb = -5.8f,
            bands = listOf(PeqBand(52f, 5.6f, 0.7f, "LSQ"), PeqBand(240f, -1.6f, 1.0f), PeqBand(4800f, -2.4f, 2.2f), PeqBand(8200f, -1.8f, 2.5f))
        ),
        AutoEqProfile(
            id = "grado_sr80x", modelName = "SR80x", brand = "Grado", formFactor = "Over-Ear",
            source = "Oratory1990", preampDb = -5.6f,
            bands = listOf(PeqBand(50f, 5.4f, 0.7f, "LSQ"), PeqBand(2200f, -4.4f, 1.8f), PeqBand(4800f, -3.2f, 2.4f), PeqBand(8500f, -2.8f, 2.8f))
        ),
        // ==================== MOONDROP, TRUTHEAR, THIEAUDIO, SIMGOT, AFUL ====================
        AutoEqProfile(
            id = "moondrop_variations", modelName = "Variations", brand = "Moondrop", formFactor = "IEM",
            source = "Crinacle", preampDb = -2.4f,
            bands = listOf(PeqBand(60f, -1.4f, 0.85f), PeqBand(220f, 2.2f, 1.1f), PeqBand(3400f, -1.2f, 2.0f), PeqBand(10500f, -1.4f, 2.4f))
        ),
        AutoEqProfile(
            id = "moondrop_dusk_analog", modelName = "x Crinacle DUSK (Analog)", brand = "Moondrop", formFactor = "IEM",
            source = "Crinacle", preampDb = -2.0f,
            bands = listOf(PeqBand(55f, 1.6f, 0.8f, "LSQ"), PeqBand(280f, 0.8f, 1.1f), PeqBand(3600f, -1.4f, 2.0f), PeqBand(12500f, -1.8f, 2.4f))
        ),
        AutoEqProfile(
            id = "moondrop_kato", modelName = "KATO", brand = "Moondrop", formFactor = "IEM",
            source = "Crinacle", preampDb = -2.2f,
            bands = listOf(PeqBand(55f, 1.8f, 0.8f, "LSQ"), PeqBand(240f, -0.8f, 1.1f), PeqBand(4800f, -1.6f, 2.4f), PeqBand(9500f, 1.6f, 2.0f))
        ),
        AutoEqProfile(
            id = "moondrop_may", modelName = "May (Standard)", brand = "Moondrop", formFactor = "IEM",
            source = "Squiglink", preampDb = -2.4f,
            bands = listOf(PeqBand(62f, -1.2f, 0.85f), PeqBand(260f, 0.9f, 1.1f), PeqBand(4400f, -1.8f, 2.2f), PeqBand(8200f, -2.0f, 2.6f))
        ),
        AutoEqProfile(
            id = "moondrop_space_travel", modelName = "Space Travel", brand = "Moondrop", formFactor = "TWS",
            source = "Crinacle", preampDb = -2.6f,
            bands = listOf(PeqBand(58f, 1.6f, 0.8f), PeqBand(240f, -1.2f, 1.1f), PeqBand(3200f, 1.8f, 1.9f), PeqBand(7800f, -2.2f, 2.6f))
        ),
        AutoEqProfile(
            id = "truthear_nova", modelName = "Nova", brand = "Truthear", formFactor = "IEM",
            source = "Crinacle", preampDb = -1.6f,
            bands = listOf(PeqBand(60f, -0.8f, 0.85f), PeqBand(210f, 1.4f, 1.1f), PeqBand(3400f, -1.2f, 2.0f), PeqBand(9200f, 1.0f, 2.2f))
        ),
        AutoEqProfile(
            id = "truthear_hola", modelName = "Hola", brand = "Truthear", formFactor = "IEM",
            source = "Squiglink", preampDb = -2.6f,
            bands = listOf(PeqBand(65f, -1.0f, 0.85f), PeqBand(240f, -1.2f, 1.1f), PeqBand(3200f, 2.0f, 1.8f), PeqBand(7800f, 2.2f, 2.0f))
        ),
        AutoEqProfile(
            id = "truthear_gate", modelName = "Gate", brand = "Truthear", formFactor = "IEM",
            source = "Squiglink", preampDb = -2.0f,
            bands = listOf(PeqBand(55f, 1.2f, 0.8f), PeqBand(260f, -0.8f, 1.1f), PeqBand(4600f, -1.4f, 2.2f), PeqBand(9500f, 1.5f, 2.2f))
        ),
        AutoEqProfile(
            id = "thieaudio_monarch_mk3", modelName = "Monarch MKIII", brand = "ThieAudio", formFactor = "IEM",
            source = "Crinacle", preampDb = -2.2f,
            bands = listOf(PeqBand(62f, -1.4f, 0.85f), PeqBand(230f, 1.2f, 1.1f), PeqBand(3400f, -1.0f, 2.0f), PeqBand(12000f, -1.8f, 2.4f))
        ),
        AutoEqProfile(
            id = "thieaudio_hype_4", modelName = "Hype 4", brand = "ThieAudio", formFactor = "IEM",
            source = "Crinacle", preampDb = -2.6f,
            bands = listOf(PeqBand(65f, -2.0f, 0.8f), PeqBand(240f, 1.0f, 1.1f), PeqBand(3200f, 1.2f, 1.8f), PeqBand(11500f, -2.0f, 2.4f))
        ),
        AutoEqProfile(
            id = "simgot_ea500_lm", modelName = "EA500 LM", brand = "Simgot", formFactor = "IEM",
            source = "Squiglink", preampDb = -2.8f,
            bands = listOf(PeqBand(68f, -1.4f, 0.85f), PeqBand(240f, 0.8f, 1.1f), PeqBand(3400f, -2.2f, 2.0f), PeqBand(7800f, -2.4f, 2.6f))
        ),
        AutoEqProfile(
            id = "simgot_em6l", modelName = "EM6L Phoenix", brand = "Simgot", formFactor = "IEM",
            source = "Squiglink", preampDb = -2.2f,
            bands = listOf(PeqBand(58f, -1.0f, 0.85f), PeqBand(230f, 1.0f, 1.1f), PeqBand(5200f, -1.8f, 2.4f), PeqBand(10500f, -1.6f, 2.2f))
        ),
        AutoEqProfile(
            id = "simgot_supermix_4", modelName = "SuperMix 4", brand = "Simgot", formFactor = "IEM",
            source = "Squiglink", preampDb = -2.0f,
            bands = listOf(PeqBand(58f, -1.2f, 0.85f), PeqBand(220f, 1.4f, 1.1f), PeqBand(3600f, -1.2f, 2.0f), PeqBand(11000f, -1.4f, 2.4f))
        ),
        AutoEqProfile(
            id = "aful_performer_5", modelName = "Performer 5", brand = "AFUL", formFactor = "IEM",
            source = "Squiglink", preampDb = -2.4f,
            bands = listOf(PeqBand(65f, -1.6f, 0.85f), PeqBand(250f, -1.0f, 1.1f), PeqBand(3200f, 1.6f, 1.8f), PeqBand(8200f, 1.8f, 2.2f))
        ),
        AutoEqProfile(
            id = "aful_explorer", modelName = "Explorer", brand = "AFUL", formFactor = "IEM",
            source = "Squiglink", preampDb = -3.2f,
            bands = listOf(PeqBand(70f, -2.2f, 0.8f), PeqBand(250f, -1.6f, 1.0f), PeqBand(3100f, 3.0f, 1.7f), PeqBand(6800f, 2.2f, 2.0f))
        ),
        // ==================== 7HZ, LETSHUOER, KIWI EARS, DUNU, TANCHJIM, XENNS ====================
        AutoEqProfile(
            id = "7hz_zero_2", modelName = "Salnotes Zero:2", brand = "7Hz x Crinacle", formFactor = "IEM",
            source = "Crinacle", preampDb = -2.2f,
            bands = listOf(PeqBand(65f, -1.4f, 0.85f), PeqBand(260f, -0.8f, 1.1f), PeqBand(3200f, 1.4f, 1.9f), PeqBand(9500f, 1.6f, 2.0f))
        ),
        AutoEqProfile(
            id = "letshuoer_s12_pro", modelName = "S12 Pro", brand = "Letshuoer", formFactor = "IEM",
            source = "Crinacle", preampDb = -3.4f,
            bands = listOf(PeqBand(72f, -1.8f, 0.85f), PeqBand(240f, -1.0f, 1.1f), PeqBand(4800f, -2.8f, 2.2f), PeqBand(8200f, -3.0f, 2.8f))
        ),
        AutoEqProfile(
            id = "kiwi_ears_orchestra_lite", modelName = "Orchestra Lite", brand = "Kiwi Ears", formFactor = "IEM",
            source = "Squiglink", preampDb = -2.8f,
            bands = listOf(PeqBand(52f, 2.6f, 0.75f, "LSQ"), PeqBand(260f, -1.2f, 1.1f), PeqBand(3400f, 1.2f, 1.8f), PeqBand(9800f, 1.8f, 2.2f))
        ),
        AutoEqProfile(
            id = "kiwi_ears_quintet", modelName = "Quintet", brand = "Kiwi Ears", formFactor = "IEM",
            source = "Squiglink", preampDb = -2.4f,
            bands = listOf(PeqBand(62f, -1.2f, 0.85f), PeqBand(240f, 0.9f, 1.1f), PeqBand(5400f, -2.0f, 2.4f), PeqBand(11500f, -1.8f, 2.4f))
        ),
        AutoEqProfile(
            id = "dunu_davinci", modelName = "DaVinci", brand = "DUNU x Gizaudio", formFactor = "IEM",
            source = "Squiglink", preampDb = -3.0f,
            bands = listOf(PeqBand(68f, -2.4f, 0.8f), PeqBand(220f, -1.6f, 1.0f), PeqBand(3400f, 2.2f, 1.8f), PeqBand(8800f, 1.8f, 2.2f))
        ),
        AutoEqProfile(
            id = "dunu_titan_s", modelName = "Titan S", brand = "DUNU", formFactor = "IEM",
            source = "Crinacle", preampDb = -3.4f,
            bands = listOf(PeqBand(52f, 3.2f, 0.75f, "LSQ"), PeqBand(260f, 0.8f, 1.1f), PeqBand(4200f, -1.8f, 2.2f), PeqBand(8400f, -1.6f, 2.6f))
        ),
        AutoEqProfile(
            id = "tanchjim_origin", modelName = "Origin", brand = "Tanchjim", formFactor = "IEM",
            source = "Squiglink", preampDb = -2.4f,
            bands = listOf(PeqBand(55f, 2.0f, 0.8f, "LSQ"), PeqBand(250f, -0.8f, 1.1f), PeqBand(3200f, -1.0f, 2.0f), PeqBand(9200f, 1.4f, 2.2f))
        ),
        AutoEqProfile(
            id = "xenns_mangird_tea_pro", modelName = "Mangird Tea Pro", brand = "XENNS", formFactor = "IEM",
            source = "Squiglink", preampDb = -2.2f,
            bands = listOf(PeqBand(62f, -1.4f, 0.85f), PeqBand(230f, -0.8f, 1.1f), PeqBand(3200f, 1.4f, 1.8f), PeqBand(8400f, -1.2f, 2.4f))
        ),
        AutoEqProfile(
            id = "chu_tangzu_fudu", modelName = "Fudu Verse 1", brand = "Tangzu", formFactor = "IEM",
            source = "Squiglink", preampDb = -3.0f,
            bands = listOf(PeqBand(75f, -2.2f, 0.8f), PeqBand(260f, -1.4f, 1.0f), PeqBand(3200f, 2.4f, 1.8f), PeqBand(7800f, 2.2f, 2.0f))
        ),
        AutoEqProfile(
            id = "qkz_x_hbb", modelName = "x HBB", brand = "QKZ", formFactor = "IEM",
            source = "Squiglink", preampDb = -4.0f,
            bands = listOf(PeqBand(78f, -3.6f, 0.75f), PeqBand(240f, -2.4f, 0.95f), PeqBand(3200f, 3.2f, 1.7f), PeqBand(7500f, 2.4f, 2.0f))
        ),
        // ==================== SHURE, ETYMOTIC, FINAL AUDIO, FIIO, CAMPFIRE ====================
        AutoEqProfile(
            id = "shure_se215", modelName = "SE215", brand = "Shure", formFactor = "IEM",
            source = "Oratory1990", preampDb = -4.6f,
            bands = listOf(PeqBand(85f, -2.8f, 0.8f), PeqBand(240f, -2.6f, 1.0f), PeqBand(3400f, 4.2f, 1.6f), PeqBand(8200f, 3.8f, 1.9f))
        ),
        AutoEqProfile(
            id = "etymotic_er2xr", modelName = "ER2XR", brand = "Etymotic", formFactor = "IEM",
            source = "Crinacle", preampDb = -2.4f,
            bands = listOf(PeqBand(52f, 1.8f, 0.8f, "LSQ"), PeqBand(2800f, -1.6f, 1.8f), PeqBand(6500f, 1.8f, 2.0f), PeqBand(10500f, 2.0f, 1.9f))
        ),
        AutoEqProfile(
            id = "final_e3000", modelName = "E3000", brand = "Final Audio", formFactor = "IEM",
            source = "Crinacle", preampDb = -3.6f,
            bands = listOf(PeqBand(80f, -2.8f, 0.8f), PeqBand(260f, -2.0f, 1.0f), PeqBand(3200f, 3.0f, 1.7f), PeqBand(7800f, 2.2f, 2.0f))
        ),
        AutoEqProfile(
            id = "fiio_ft1", modelName = "FT1 (Closed)", brand = "FiiO", formFactor = "Over-Ear",
            source = "Oratory1990", preampDb = -3.2f,
            bands = listOf(PeqBand(68f, -2.2f, 0.85f), PeqBand(240f, -1.4f, 1.1f), PeqBand(2800f, 2.2f, 1.8f), PeqBand(6200f, -1.8f, 2.4f))
        ),
        AutoEqProfile(
            id = "fiio_fh3", modelName = "FH3", brand = "FiiO", formFactor = "IEM",
            source = "Crinacle", preampDb = -3.0f,
            bands = listOf(PeqBand(65f, -2.2f, 0.85f), PeqBand(240f, -1.2f, 1.1f), PeqBand(3800f, -1.8f, 2.2f), PeqBand(8200f, 2.2f, 2.0f))
        ),
        AutoEqProfile(
            id = "campfire_andromeda_2020", modelName = "Andromeda (2020)", brand = "Campfire Audio", formFactor = "IEM",
            source = "Crinacle", preampDb = -3.6f,
            bands = listOf(PeqBand(55f, 2.2f, 0.8f, "LSQ"), PeqBand(240f, -2.4f, 1.0f), PeqBand(3200f, 3.2f, 1.7f), PeqBand(9500f, -2.2f, 2.4f))
        ),
        // ==================== TWS & CONSUMER FLAGSHIPS ====================
        AutoEqProfile(
            id = "nothing_ear_2024", modelName = "Ear (2024)", brand = "Nothing", formFactor = "TWS",
            source = "Squiglink", preampDb = -3.4f,
            bands = listOf(PeqBand(72f, -2.8f, 0.8f), PeqBand(250f, -1.4f, 1.1f), PeqBand(3200f, 2.4f, 1.8f), PeqBand(7600f, -2.2f, 2.6f))
        ),
        AutoEqProfile(
            id = "google_pixel_buds_pro_2", modelName = "Pixel Buds Pro 2", brand = "Google", formFactor = "TWS",
            source = "RTINGS", preampDb = -3.0f,
            bands = listOf(PeqBand(68f, -1.8f, 0.85f), PeqBand(260f, -1.2f, 1.1f), PeqBand(3400f, 2.4f, 1.8f), PeqBand(8200f, 1.8f, 2.2f))
        ),
        AutoEqProfile(
            id = "oneplus_buds_pro_3", modelName = "Buds Pro 3", brand = "OnePlus", formFactor = "TWS",
            source = "Squiglink", preampDb = -3.4f,
            bands = listOf(PeqBand(68f, -2.6f, 0.8f), PeqBand(240f, -1.6f, 1.0f), PeqBand(3100f, 2.4f, 1.8f), PeqBand(8400f, -2.0f, 2.6f))
        ),
        AutoEqProfile(
            id = "huawei_freebuds_pro_3", modelName = "FreeBuds Pro 3", brand = "Huawei", formFactor = "TWS",
            source = "Squiglink", preampDb = -2.8f,
            bands = listOf(PeqBand(62f, -1.8f, 0.85f), PeqBand(260f, -1.0f, 1.1f), PeqBand(3400f, 2.0f, 1.8f), PeqBand(7800f, -1.8f, 2.4f))
        ),
        AutoEqProfile(
            id = "technics_eah_az80", modelName = "EAH-AZ80", brand = "Technics", formFactor = "TWS",
            source = "Crinacle", preampDb = -2.6f,
            bands = listOf(PeqBand(65f, -1.6f, 0.85f), PeqBand(240f, -1.2f, 1.1f), PeqBand(3200f, 1.8f, 1.8f), PeqBand(7800f, 1.6f, 2.2f))
        ),
        AutoEqProfile(
            id = "bowers_px7_s2e", modelName = "Px7 S2e", brand = "Bowers & Wilkins", formFactor = "Over-Ear",
            source = "RTINGS", preampDb = -4.2f,
            bands = listOf(PeqBand(68f, -3.6f, 0.8f), PeqBand(220f, -2.2f, 1.0f), PeqBand(3200f, 3.4f, 1.7f), PeqBand(8400f, -2.0f, 2.4f))
        ),
        AutoEqProfile(
            id = "bowers_px8", modelName = "Px8", brand = "Bowers & Wilkins", formFactor = "Over-Ear",
            source = "RTINGS", preampDb = -4.4f,
            bands = listOf(PeqBand(65f, -3.8f, 0.8f), PeqBand(210f, -2.6f, 1.0f), PeqBand(3100f, 3.6f, 1.7f), PeqBand(7600f, 2.0f, 2.2f))
        ),
        AutoEqProfile(
            id = "bo_beoplay_h95", modelName = "Beoplay H95", brand = "Bang & Olufsen", formFactor = "Over-Ear",
            source = "Oratory1990", preampDb = -3.8f,
            bands = listOf(PeqBand(62f, -2.6f, 0.85f), PeqBand(240f, -1.8f, 1.0f), PeqBand(3000f, 3.2f, 1.7f), PeqBand(7800f, 2.0f, 2.2f))
        ),
        AutoEqProfile(
            id = "marshall_major_iv", modelName = "Major IV", brand = "Marshall", formFactor = "Over-Ear",
            source = "RTINGS", preampDb = -4.6f,
            bands = listOf(PeqBand(75f, -3.4f, 0.8f), PeqBand(240f, -2.4f, 1.0f), PeqBand(2900f, 3.8f, 1.7f), PeqBand(7200f, 2.8f, 2.0f))
        ),
        AutoEqProfile(
            id = "anker_soundcore_q45", modelName = "Soundcore Space Q45", brand = "Anker", formFactor = "Over-Ear",
            source = "RTINGS", preampDb = -4.0f,
            bands = listOf(PeqBand(65f, -3.2f, 0.8f), PeqBand(230f, -1.8f, 1.0f), PeqBand(3200f, 2.8f, 1.8f), PeqBand(7800f, -3.0f, 2.6f))
        ),
        AutoEqProfile(
            id = "anker_liberty_4_nc", modelName = "Soundcore Liberty 4 NC", brand = "Anker", formFactor = "TWS",
            source = "Squiglink", preampDb = -4.2f,
            bands = listOf(PeqBand(70f, -3.4f, 0.8f), PeqBand(240f, -1.8f, 1.0f), PeqBand(3400f, 2.6f, 1.8f), PeqBand(8200f, -2.8f, 2.6f))
        ),
        AutoEqProfile(
            id = "jbl_tour_pro_3", modelName = "Tour Pro 3", brand = "JBL", formFactor = "TWS",
            source = "RTINGS", preampDb = -2.4f,
            bands = listOf(PeqBand(62f, -1.4f, 0.85f), PeqBand(260f, -0.8f, 1.1f), PeqBand(3400f, 1.6f, 1.8f), PeqBand(8200f, 1.4f, 2.2f))
        ),
        AutoEqProfile(
            id = "shokz_openfit_2", modelName = "OpenFit 2 (Air-Conduction)", brand = "Shokz", formFactor = "Open-Ear",
            source = "RTINGS", preampDb = -3.8f,
            bands = listOf(PeqBand(82f, 3.6f, 0.75f, "LSQ"), PeqBand(340f, -2.0f, 1.0f), PeqBand(2900f, 2.6f, 1.7f), PeqBand(7200f, 2.8f, 2.0f))
        ),
    )
}
