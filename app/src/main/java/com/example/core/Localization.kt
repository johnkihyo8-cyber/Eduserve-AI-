package com.example.core

enum class AppLanguage(val code: String, val label: String) {
    SW("SW", "Kiswahili"),
    EN("EN", "English");

    companion object {
        fun fromCode(code: String?): AppLanguage =
            entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: SW
    }
}

fun tr(lang: AppLanguage, sw: String, en: String): String =
    if (lang == AppLanguage.SW) sw else en

val TANZANIA_SUBJECTS = listOf(
    "Mathematics",
    "Biology",
    "Chemistry",
    "Physics",
    "English",
    "Kiswahili",
    "Geography",
    "History",
    "Civics",
    "Commerce",
    "Bookkeeping",
    "Computer Science"
)

val FORM_LEVELS = listOf("Form 1", "Form 2", "Form 3", "Form 4", "Form 5", "Form 6")

const val OWNER_EMAIL = "johnkihyo8@gmail.com"
