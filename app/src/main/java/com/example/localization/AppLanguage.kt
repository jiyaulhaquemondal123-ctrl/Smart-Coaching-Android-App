package com.example.localization

enum class AppLanguage(val code: String, val nativeLabel: String, val shortCode: String) {
    ENGLISH("en", "English", "EN"),
    BENGALI("bn", "বাংলা", "বাং"),
    HINDI("hi", "हिन्दी", "हिं");

    companion object {
        fun fromCode(code: String?): AppLanguage =
            entries.firstOrNull { it.code == code } ?: ENGLISH
    }
}
