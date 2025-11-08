package com.hernan.fiscela.basemovil.utils

object TagExtractor {


    fun extractTags(text: String): List<String> {
        val regex = "#(\\w+)".toRegex()
        return regex.findAll(text)
            .map { it.groupValues[1].lowercase() }
            .distinct()
            .toList()
    }

    fun highlightTags(text: String): String {
        return text.replace("#(\\w+)".toRegex()) { matchResult ->
            "🏷️ #${matchResult.groupValues[1]}"
        }
    }

    fun hasTag(text: String): Boolean {
        return "#\\w+".toRegex().containsMatchIn(text)
    }
}