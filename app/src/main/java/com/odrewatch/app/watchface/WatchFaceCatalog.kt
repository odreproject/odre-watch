package com.odrewatch.app.watchface

import com.odrewatch.app.model.WatchFaceCategory
import com.odrewatch.app.model.WatchFacePreset
import com.odrewatch.app.model.WatchFaceStyleType

object WatchFaceCatalog {
    val presets: List<WatchFacePreset> = listOf(
        WatchFacePreset(
            id = "wf_galaxy_ultra",
            name = "Galaxy Ultra Orbit",
            subtitle = "Cincin komplikasi Galaxy Watch dengan aksen cyan & baterai melingkar",
            category = WatchFaceCategory.GALAXY_STYLE,
            primaryHex = 0xFF38BDF8,
            secondaryHex = 0xFF10B981,
            backgroundHex = 0xFF070B14,
            styleType = WatchFaceStyleType.GALAXY_ULTRA_ORBIT
        ),
        WatchFacePreset(
            id = "wf_galaxy_chronos",
            name = "Galaxy Chronos Pro",
            subtitle = "Dial analog mewah bergaya Galaxy Watch Classic dengan sub-dial detik",
            category = WatchFaceCategory.GALAXY_STYLE,
            primaryHex = 0xFFF59E0B,
            secondaryHex = 0xFFE2E8F0,
            backgroundHex = 0xFF0B0F19,
            styleType = WatchFaceStyleType.GALAXY_CHRONOS_PRO
        ),
        WatchFacePreset(
            id = "wf_neon_matrix",
            name = "Neon Matrix Cyber",
            subtitle = "Grid futuristik cyberpunk dengan kontras tinggi & bar detak jantung",
            category = WatchFaceCategory.FUTURISTIK,
            primaryHex = 0xFF22D3EE,
            secondaryHex = 0xFFA855F7,
            backgroundHex = 0xFF080515,
            styleType = WatchFaceStyleType.NEON_MATRIX_CYBER
        ),
        WatchFacePreset(
            id = "wf_obsidian_minimal",
            name = "Obsidian Minimal",
            subtitle = "AMOLED hemat daya dengan jarum tipis presisi dan tanggal bersih",
            category = WatchFaceCategory.MINIMALIS,
            primaryHex = 0xFFF8FAFC,
            secondaryHex = 0xFF64748B,
            backgroundHex = 0xFF020408,
            styleType = WatchFaceStyleType.OBSIDIAN_MINIMAL
        ),
        WatchFacePreset(
            id = "wf_aero_sport",
            name = "Aero Chrono Sport",
            subtitle = "Takimeter sport dengan arc langkah harian dan indikator kalori",
            category = WatchFaceCategory.SPORTY,
            primaryHex = 0xFFFB7185,
            secondaryHex = 0xFF38BDF8,
            backgroundHex = 0xFF0D1117,
            styleType = WatchFaceStyleType.AERO_CHRONO_SPORT
        ),
        WatchFacePreset(
            id = "wf_pulse_digital",
            name = "Pulse Digital Grid",
            subtitle = "Jam digital besar dua baris ala smartwatch modern",
            category = WatchFaceCategory.DIGITAL,
            primaryHex = 0xFF34D399,
            secondaryHex = 0xFF38BDF8,
            backgroundHex = 0xFF091017,
            styleType = WatchFaceStyleType.PULSE_DIGITAL_GRID
        ),
        WatchFacePreset(
            id = "wf_bauhaus_analog",
            name = "Classic Bauhaus Dial",
            subtitle = "Desain analog geometris klasik dengan indeks jam yang tajam",
            category = WatchFaceCategory.ANALOG,
            primaryHex = 0xFFEAB308,
            secondaryHex = 0xFFCBD5E1,
            backgroundHex = 0xFF111827,
            styleType = WatchFaceStyleType.CLASSIC_BAUHAUS_DIAL
        ),
        WatchFacePreset(
            id = "wf_quantum_radar",
            name = "Quantum Radar",
            subtitle = "Sapuan radar melingkar futuristik dengan readout digital presisi",
            category = WatchFaceCategory.FUTURISTIK,
            primaryHex = 0xFF818CF8,
            secondaryHex = 0xFF2DD4BF,
            backgroundHex = 0xFF070A16,
            styleType = WatchFaceStyleType.QUANTUM_RADAR
        ),
        WatchFacePreset(
            id = "wf_horizon_dual",
            name = "Horizon Dual Time",
            subtitle = "Tata letak digital split-screen dengan progress bar baterai & langkah",
            category = WatchFaceCategory.DIGITAL,
            primaryHex = 0xFF60A5FA,
            secondaryHex = 0xFFF472B6,
            backgroundHex = 0xFF0A0E17,
            styleType = WatchFaceStyleType.HORIZON_DUAL_TIME
        ),
        WatchFacePreset(
            id = "wf_trail_pro",
            name = "Trail Pro Telemetry",
            subtitle = "Kompas & telemetri olahraga outdoor bergaya Galaxy Watch Ultra",
            category = WatchFaceCategory.SPORTY,
            primaryHex = 0xFFFB923C,
            secondaryHex = 0xFF4ADE80,
            backgroundHex = 0xFF0C1015,
            styleType = WatchFaceStyleType.TRAIL_PRO_TELEMETRY
        )
    )
}
