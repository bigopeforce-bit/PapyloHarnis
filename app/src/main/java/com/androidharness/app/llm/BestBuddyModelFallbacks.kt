package com.androidharness.app.llm

import android.content.Context
import java.io.BufferedReader

/**
 * BestBuddy-shipped model fallback candidates (merged reference list).
 * Kept as a static asset so O2OAgent can suggest/inspect known model IDs
 * without changing live provider routing behavior.
 */
object BestBuddyModelFallbacks {
    const val ASSET_PATH = "opencode-models-fallback.txt"

    fun parse(raw: String): List<String> = raw.lineSequence()
        .map { it.trim() }
        .filter { it.isNotEmpty() && !it.startsWith("#") }
        .distinct()
        .toList()

    fun load(context: Context): List<String> = runCatching {
        context.assets.open(ASSET_PATH).bufferedReader().use(BufferedReader::readText)
    }.map(::parse).getOrDefault(emptyList())
}
