package com.example.domain.calculations

data class UnitCategoryItem(
    val id: String,
    val nameTr: String,
    val iconName: String,
    val units: List<UnitDefinition>
)

data class UnitDefinition(
    val name: String,
    val symbol: String,
    val factorToBase: Double, // multiply by this to get base unit (for linear)
    val isTemperature: Boolean = false
)

object UnitConverterEngine {

    val categories: List<UnitCategoryItem> = listOf(
        // 1. Uzunluk (Base: Metre)
        UnitCategoryItem(
            id = "length",
            nameTr = "Uzunluk",
            iconName = "straighten",
            units = listOf(
                UnitDefinition("Metre", "m", 1.0),
                UnitDefinition("Milimetre", "mm", 0.001),
                UnitDefinition("Santimetre", "cm", 0.01),
                UnitDefinition("Kilometre", "km", 1000.0),
                UnitDefinition("İnç", "in", 0.0254),
                UnitDefinition("Fit / Ayak", "ft", 0.3048),
                UnitDefinition("Yarda", "yd", 0.9144),
                UnitDefinition("Mil (Kara)", "mi", 1609.344),
                UnitDefinition("Mikrometre / Mikron", "µm", 1e-6)
            )
        ),
        // 2. Alan (Base: m²)
        UnitCategoryItem(
            id = "area",
            nameTr = "Alan",
            iconName = "crop_square",
            units = listOf(
                UnitDefinition("Metrekare", "m²", 1.0),
                UnitDefinition("Milimetrekare", "mm²", 1e-6),
                UnitDefinition("Santimetrekare", "cm²", 1e-4),
                UnitDefinition("Kilometrekare", "km²", 1e6),
                UnitDefinition("İnçkare", "in²", 0.00064516),
                UnitDefinition("Fitkare", "ft²", 0.092903),
                UnitDefinition("Hektar", "ha", 10000.0),
                UnitDefinition("Dönüm (Dekar)", "dönüm", 1000.0)
            )
        ),
        // 3. Hacim (Base: m³)
        UnitCategoryItem(
            id = "volume",
            nameTr = "Hacim",
            iconName = "view_in_ar",
            units = listOf(
                UnitDefinition("Metreküp", "m³", 1.0),
                UnitDefinition("Litre", "L", 0.001),
                UnitDefinition("Santimetreküp", "cm³", 1e-6),
                UnitDefinition("Milimetreküp", "mm³", 1e-9),
                UnitDefinition("Mililitre", "mL", 1e-6),
                UnitDefinition("Desimetreküp", "dm³", 0.001),
                UnitDefinition("İnçküp", "in³", 1.6387064e-5),
                UnitDefinition("Fitküp", "ft³", 0.0283168),
                UnitDefinition("Galon (ABD)", "gal US", 0.00378541),
                UnitDefinition("Galon (İngiliz)", "gal UK", 0.00454609)
            )
        ),
        // 4. Kütle (Base: Kilogram)
        UnitCategoryItem(
            id = "mass",
            nameTr = "Kütle (ve Ağırlık Eşdeğeri)",
            iconName = "scale",
            units = listOf(
                UnitDefinition("Kilogram", "kg", 1.0),
                UnitDefinition("Gram", "g", 0.001),
                UnitDefinition("Miligram", "mg", 1e-6),
                UnitDefinition("Metrik Ton", "t", 1000.0),
                UnitDefinition("Pound / Libre", "lb", 0.45359237),
                UnitDefinition("Ons (Ounce)", "oz", 0.028349523125)
            )
        ),
        // 5. Kuvvet (Base: Newton)
        UnitCategoryItem(
            id = "force",
            nameTr = "Kuvvet",
            iconName = "fitness_center",
            units = listOf(
                UnitDefinition("Newton", "N", 1.0),
                UnitDefinition("Kilonewton", "kN", 1000.0),
                UnitDefinition("Meganewton", "MN", 1e6),
                UnitDefinition("Kilogram-kuvvet", "kgf", 9.80665),
                UnitDefinition("Metrik Ton-kuvvet", "tonf", 9806.65),
                UnitDefinition("Pound-kuvvet", "lbf", 4.4482216152605),
                UnitDefinition("Dyn", "dyn", 1e-5)
            )
        ),
        // 6. Basınç (Base: Pascal)
        UnitCategoryItem(
            id = "pressure",
            nameTr = "Basınç",
            iconName = "compress",
            units = listOf(
                UnitDefinition("Bar", "bar", 100000.0),
                UnitDefinition("Pascal", "Pa", 1.0),
                UnitDefinition("Kilopascal", "kPa", 1000.0),
                UnitDefinition("Megapascal", "MPa", 1e6),
                UnitDefinition("Psi (lbf/in²)", "psi", 6894.757293168),
                UnitDefinition("Atmosfer (Standart)", "atm", 101325.0),
                UnitDefinition("Torr / mmHg", "mmHg", 133.322387415),
                UnitDefinition("Metre Su Sütunu", "mSS", 9806.65),
                UnitDefinition("kgf/cm² (Teknik Atmosfer)", "kgf/cm²", 98066.5)
            )
        ),
        // 7. Gerilme (Base: Megapascal / N/mm²)
        UnitCategoryItem(
            id = "stress",
            nameTr = "Gerilme",
            iconName = "swap_horiz",
            units = listOf(
                UnitDefinition("Megapascal (N/mm²)", "MPa", 1.0),
                UnitDefinition("Gigapascal", "GPa", 1000.0),
                UnitDefinition("Pascal", "Pa", 1e-6),
                UnitDefinition("Kilopascal", "kPa", 0.001),
                UnitDefinition("Bar", "bar", 0.1),
                UnitDefinition("Psi", "psi", 0.006894757293),
                UnitDefinition("Ksi (1000 psi)", "ksi", 6.894757293),
                UnitDefinition("kgf/mm²", "kgf/mm²", 9.80665)
            )
        ),
        // 8. Enerji / İş (Base: Joule)
        UnitCategoryItem(
            id = "energy",
            nameTr = "Enerji",
            iconName = "bolt",
            units = listOf(
                UnitDefinition("Joule", "J", 1.0),
                UnitDefinition("Kilojoule", "kJ", 1000.0),
                UnitDefinition("Megajoule", "MJ", 1e6),
                UnitDefinition("Vatsaat", "Wh", 3600.0),
                UnitDefinition("Kilovatsaat", "kWh", 3.6e6),
                UnitDefinition("Kalori", "cal", 4.184),
                UnitDefinition("Kilokalori", "kcal", 4184.0),
                UnitDefinition("BTU (İngiliz Isı Birimi)", "BTU", 1055.06),
                UnitDefinition("Foot-Pound", "ft·lbf", 1.35582)
            )
        ),
        // 9. Güç (Base: Watt)
        UnitCategoryItem(
            id = "power",
            nameTr = "Güç",
            iconName = "electric_meter",
            units = listOf(
                UnitDefinition("Kilovat", "kW", 1000.0),
                UnitDefinition("Watt", "W", 1.0),
                UnitDefinition("Megavat", "MW", 1e6),
                UnitDefinition("Beygir Gücü (Metrik BG)", "PS / CV", 735.49875),
                UnitDefinition("Beygir Gücü (İngiliz HP)", "hp", 745.69987),
                UnitDefinition("BTU/saat", "BTU/h", 0.293071)
            )
        ),
        // 10. Tork (Base: N·m)
        UnitCategoryItem(
            id = "torque",
            nameTr = "Tork (Döndürme Momenti)",
            iconName = "rotate_right",
            units = listOf(
                UnitDefinition("Newton-metre", "N·m", 1.0),
                UnitDefinition("Kilonewton-metre", "kN·m", 1000.0),
                UnitDefinition("Newton-milimetre", "N·mm", 0.001),
                UnitDefinition("Kilogram-kuvvet-metre", "kgf·m", 9.80665),
                UnitDefinition("Pound-foot", "lbf·ft", 1.355818),
                UnitDefinition("Pound-inch", "lbf·in", 0.1129848)
            )
        ),
        // 11. Sıcaklık
        UnitCategoryItem(
            id = "temperature",
            nameTr = "Sıcaklık",
            iconName = "thermostat",
            units = listOf(
                UnitDefinition("Celsius", "°C", 1.0, isTemperature = true),
                UnitDefinition("Fahrenheit", "°F", 1.0, isTemperature = true),
                UnitDefinition("Kelvin", "K", 1.0, isTemperature = true),
                UnitDefinition("Rankine", "°R", 1.0, isTemperature = true)
            )
        ),
        // 12. Hız (Base: m/s)
        UnitCategoryItem(
            id = "speed",
            nameTr = "Hız",
            iconName = "speed",
            units = listOf(
                UnitDefinition("Metre / saniye", "m/s", 1.0),
                UnitDefinition("Milimetre / saniye (Titreşim)", "mm/s", 0.001),
                UnitDefinition("İnç / saniye (IPS)", "in/s", 0.0254),
                UnitDefinition("Kilometre / saat", "km/h", 1.0 / 3.6),
                UnitDefinition("Mil / saat", "mph", 0.44704),
                UnitDefinition("Düğüm (Knot)", "kn", 0.514444),
                UnitDefinition("Fit / saniye", "ft/s", 0.3048)
            )
        ),
        // 13. Devir ve Açısal Hız (Base: rad/s)
        UnitCategoryItem(
            id = "angular_velocity",
            nameTr = "Devir ve Açısal Hız",
            iconName = "sync",
            units = listOf(
                UnitDefinition("Radyan / saniye", "rad/s", 1.0),
                UnitDefinition("Devir / dakika (RPM)", "rpm", (2.0 * kotlin.math.PI) / 60.0),
                UnitDefinition("Derece / saniye", "deg/s", kotlin.math.PI / 180.0),
                UnitDefinition("Hertz (Çevrim/s)", "Hz", 2.0 * kotlin.math.PI)
            )
        ),
        // 14. İvme (Base: m/s²)
        UnitCategoryItem(
            id = "acceleration",
            nameTr = "İvme",
            iconName = "fast_forward",
            units = listOf(
                UnitDefinition("Metre / saniyekare", "m/s²", 1.0),
                UnitDefinition("Yerçekimi İvmesi (g)", "g", 9.80665),
                UnitDefinition("Santimetre / saniyekare (Gal)", "cm/s²", 0.01),
                UnitDefinition("Fit / saniyekare", "ft/s²", 0.3048)
            )
        ),
        // 15. Yoğunluk (Base: kg/m³)
        UnitCategoryItem(
            id = "density",
            nameTr = "Yoğunluk",
            iconName = "layers",
            units = listOf(
                UnitDefinition("Kilogram / metreküp", "kg/m³", 1.0),
                UnitDefinition("Gram / santimetreküp", "g/cm³", 1000.0),
                UnitDefinition("Gram / mililitre", "g/mL", 1000.0),
                UnitDefinition("Ton / metreküp", "t/m³", 1000.0),
                UnitDefinition("Pound / fitküp", "lb/ft³", 16.01846337),
                UnitDefinition("Pound / inçküp", "lb/in³", 27679.90471)
            )
        ),
        // 16. Hacimsel Debi (Base: m³/s)
        UnitCategoryItem(
            id = "flow_rate",
            nameTr = "Hacimsel Debi",
            iconName = "water",
            units = listOf(
                UnitDefinition("Metreküp / saat", "m³/h", 1.0 / 3600.0),
                UnitDefinition("Litre / dakika", "L/min", 1.0 / 60000.0),
                UnitDefinition("Litre / saniye", "L/s", 0.001),
                UnitDefinition("Metreküp / dakika", "m³/dak", 1.0 / 60.0),
                UnitDefinition("Metreküp / saniye", "m³/s", 1.0),
                UnitDefinition("Fitküp / dakika (CFM)", "CFM", 0.028316846592 / 60.0),
                UnitDefinition("Galon / dakika (ABD GPM)", "gpm", 0.003785411784 / 60.0)
            )
        ),
        // 17. Dinamik Viskozite (Base: Pa·s)
        UnitCategoryItem(
            id = "dynamic_viscosity",
            nameTr = "Dinamik Viskozite",
            iconName = "opacity",
            units = listOf(
                UnitDefinition("Pascal-saniye", "Pa·s", 1.0),
                UnitDefinition("Centipoise (cP)", "cP", 0.001),
                UnitDefinition("Poise (P)", "P", 0.1),
                UnitDefinition("Kilogram / (metre·saniye)", "kg/(m·s)", 1.0)
            )
        ),
        // 18. Kinematik Viskozite (Base: m²/s)
        UnitCategoryItem(
            id = "kinematic_viscosity",
            nameTr = "Kinematik Viskozite",
            iconName = "water_drop",
            units = listOf(
                UnitDefinition("Centistokes (cSt)", "cSt", 1e-6),
                UnitDefinition("Metrekare / saniye", "m²/s", 1.0),
                UnitDefinition("Milimetrekare / saniye", "mm²/s", 1e-6),
                UnitDefinition("Stokes (St)", "St", 1e-4)
            )
        ),
        // 19. Isıl İletkenlik (Base: W/(m·K))
        UnitCategoryItem(
            id = "thermal_conductivity",
            nameTr = "Isıl İletkenlik",
            iconName = "device_thermostat",
            units = listOf(
                UnitDefinition("Watt / (metre·Kelvin)", "W/(m·K)", 1.0),
                UnitDefinition("Kilokalori / (saat·metre·°C)", "kcal/(h·m·°C)", 1.163),
                UnitDefinition("BTU / (saat·fit·°F)", "BTU/(h·ft·°F)", 1.73073)
            )
        ),
        // 20. Özgül Isı Kapasitesi (Base: J/(kg·K))
        UnitCategoryItem(
            id = "specific_heat",
            nameTr = "Özgül Isı Kapasitesi",
            iconName = "local_fire_department",
            units = listOf(
                UnitDefinition("Joule / (kilogram·Kelvin)", "J/(kg·K)", 1.0),
                UnitDefinition("Kilojoule / (kilogram·K)", "kJ/(kg·K)", 1000.0),
                UnitDefinition("Kalori / (gram·°C)", "cal/(g·°C)", 4186.8),
                UnitDefinition("BTU / (pound·°F)", "BTU/(lb·°F)", 4186.8)
            )
        ),
        // 21. Zaman (Base: Saniye)
        UnitCategoryItem(
            id = "time",
            nameTr = "Zaman",
            iconName = "schedule",
            units = listOf(
                UnitDefinition("Saniye", "s", 1.0),
                UnitDefinition("Milisaniye", "ms", 0.001),
                UnitDefinition("Mikrosaniye", "µs", 1e-6),
                UnitDefinition("Dakika", "min", 60.0),
                UnitDefinition("Saat", "h", 3600.0),
                UnitDefinition("Gün", "gün", 86400.0)
            )
        ),
        // 22. Frekans (Base: Hertz)
        UnitCategoryItem(
            id = "frequency",
            nameTr = "Frekans",
            iconName = "graphic_eq",
            units = listOf(
                UnitDefinition("Hertz", "Hz", 1.0),
                UnitDefinition("Kilohertz", "kHz", 1000.0),
                UnitDefinition("Megahertz", "MHz", 1e6),
                UnitDefinition("Gigahertz", "GHz", 1e9),
                UnitDefinition("Devir / dakika", "rpm", 1.0 / 60.0),
                UnitDefinition("Radyan / saniye", "rad/s", 1.0 / (2.0 * kotlin.math.PI))
            )
        ),
        // 23. Elektrik Akımı (Base: Amper)
        UnitCategoryItem(
            id = "electric_current",
            nameTr = "Elektrik Akımı",
            iconName = "electrical_services",
            units = listOf(
                UnitDefinition("Amper", "A", 1.0),
                UnitDefinition("Miliamper", "mA", 0.001),
                UnitDefinition("Mikroamper", "µA", 1e-6),
                UnitDefinition("Kiloamper", "kA", 1000.0)
            )
        ),
        // 24. Elektrik Gerilimi (Base: Volt)
        UnitCategoryItem(
            id = "voltage",
            nameTr = "Gerilim (Voltaj)",
            iconName = "flash_on",
            units = listOf(
                UnitDefinition("Volt", "V", 1.0),
                UnitDefinition("Milivolt", "mV", 0.001),
                UnitDefinition("Kilovolt", "kV", 1000.0),
                UnitDefinition("Mikrovolt", "µV", 1e-6)
            )
        ),
        // 25. Elektriksel Direnç (Base: Ohm)
        UnitCategoryItem(
            id = "resistance",
            nameTr = "Elektriksel Direnç",
            iconName = "power",
            units = listOf(
                UnitDefinition("Ohm", "Ω", 1.0),
                UnitDefinition("Kiloohm", "kΩ", 1000.0),
                UnitDefinition("Megaohm", "MΩ", 1e6),
                UnitDefinition("Miliohm", "mΩ", 0.001)
            )
        ),
        // 26. Alan Atalet Momenti (Base: mm⁴)
        UnitCategoryItem(
            id = "area_inertia",
            nameTr = "Alan Atalet Momenti",
            iconName = "polyline",
            units = listOf(
                UnitDefinition("Milimetredört", "mm⁴", 1.0),
                UnitDefinition("Santimetredört", "cm⁴", 10000.0),
                UnitDefinition("Metredört", "m⁴", 1e12),
                UnitDefinition("İnçdört", "in⁴", 416231.4)
            )
        ),
        // 27. Kütlesel Atalet Momenti (Base: kg·m²)
        UnitCategoryItem(
            id = "mass_inertia",
            nameTr = "Kütlesel Atalet Momenti",
            iconName = "radio_button_checked",
            units = listOf(
                UnitDefinition("Kilogram-metrekare", "kg·m²", 1.0),
                UnitDefinition("Gram-santimetrekare", "g·cm²", 1e-7),
                UnitDefinition("Pound-fitkare", "lb·ft²", 0.04214),
                UnitDefinition("Pound-inçkare", "lb·in²", 0.0002926)
            )
        ),
        // 28. Kesme & İlerleme Hızı (İmalat, Base: m/s)
        UnitCategoryItem(
            id = "cutting_speed",
            nameTr = "Kesme ve İlerleme Hızı (CNC)",
            iconName = "precision_manufacturing",
            units = listOf(
                UnitDefinition("Metre / dakika (Vc)", "m/dak", 1.0 / 60.0),
                UnitDefinition("Surface Feet / dakika (SFM)", "SFM", 0.3048 / 60.0),
                UnitDefinition("Milimetre / dakika (Vf)", "mm/dak", 0.001 / 60.0),
                UnitDefinition("İnç / dakika (IPM)", "IPM", 0.0254 / 60.0),
                UnitDefinition("Metre / saniye", "m/s", 1.0)
            )
        ),
        // 29. Talaş Kaldırma Oranı (MRR, Base: cm³/min)
        UnitCategoryItem(
            id = "volumetric_removal",
            nameTr = "Talaş Kaldırma Debisi (MRR)",
            iconName = "layers",
            units = listOf(
                UnitDefinition("Santimetreküp / dakika", "cm³/dak", 1.0),
                UnitDefinition("İnçküp / dakika", "in³/dak", 16.387064),
                UnitDefinition("Litre / dakika", "L/dak", 1000.0)
            )
        )
    )

    fun convert(value: Double, fromUnit: UnitDefinition, toUnit: UnitDefinition): Double {
        if (fromUnit == toUnit) return value

        if (fromUnit.isTemperature && toUnit.isTemperature) {
            // First convert fromUnit to Celsius
            val celsius = when (fromUnit.symbol) {
                "°C" -> value
                "°F" -> (value - 32.0) * (5.0 / 9.0)
                "K" -> value - 273.15
                "°R" -> (value - 491.67) * (5.0 / 9.0)
                else -> value
            }
            // Then convert Celsius to toUnit
            return when (toUnit.symbol) {
                "°C" -> celsius
                "°F" -> (celsius * 9.0 / 5.0) + 32.0
                "K" -> celsius + 273.15
                "°R" -> (celsius + 273.15) * (9.0 / 5.0)
                else -> celsius
            }
        }

        // Standard linear conversion
        val baseValue = value * fromUnit.factorToBase
        return baseValue / toUnit.factorToBase
    }
}
