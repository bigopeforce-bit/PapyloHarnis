package com.androidharness.app.llm

import android.content.Context
import java.io.BufferedReader

/**
 * BestBuddy-shipped OpenCode model fallback candidates (merged reference list).
 * Bundled as an asset and also exposed as default IDs so Harness can recognize
 * them when live catalog data is unavailable.
 */
object BestBuddyModelFallbacks {
    const val ASSET_PATH = "opencode-models-fallback.txt"

    val DEFAULT_IDS: List<String> = listOf(
        "opencode/big-pickle",
        "opencode/claude-fable-5-2",
        "opencode/claude-haiku-5-5",
        "opencode/claude-opus-5-5",
        "opencode/claude-sonnet-5-5",
        "opencode/deepseek-v4-pro",
        "opencode/deepseek-v4.1-flash",
        "opencode/deepseek-v4.1-flash-free",
        "opencode/flint-40b-free",
        "opencode/gemini-3.5-flash-lite",
        "opencode/gemini-3.8-flash",
        "opencode/gemini-4-neon",
        "opencode/glm-5.3",
        "opencode/glm-5.3-flash",
        "opencode/gpt-5.1-codex-mini",
        "opencode/gpt-5.3-codex",
        "opencode/gpt-5.3-codex-spark",
        "opencode/gpt-5.4-mini",
        "opencode/gpt-5.4-nano",
        "opencode/gpt-5.5",
        "opencode/gpt-5.5-pro",
        "opencode/gpt-5.6-terra",
        "opencode/gpt-6-luna",
        "opencode/gpt-6.2-astra",
        "opencode/gpt-6.2-sol",
        "opencode/grok-4.7",
        "opencode/grok-build-0.1",
        "opencode/hy4-flash-free",
        "opencode/iceman-free",
        "opencode/kimi-k3",
        "opencode/kimi-k3.1-pro",
        "opencode/mimo-v2.6-flash-free",
        "opencode/minimax-m3",
        "opencode/mistral-large-4",
        "opencode/muse-ember-1.0",
        "opencode/muse-spark-1.3",
        "opencode/muse-wonder-1.0",
        "opencode/nemotron-3.5-lightning-free",
        "opencode/nemotron-3.5-super-vl-free",
        "opencode/qwen3.6-plus",
        "opencode/qwen3.8-flash",
        "opencode/qwen3.8-max",
        "opencode/seaglass-alpha-free",
        "opencode/tidepool-alpha-free",
    )

    fun parse(raw: String): List<String> = raw.lineSequence()
        .map { it.trim() }
        .filter { it.isNotEmpty() && !it.startsWith("#") }
        .distinct()
        .toList()

    fun load(context: Context): List<String> = runCatching {
        context.assets.open(ASSET_PATH).bufferedReader().use(BufferedReader::readText)
    }.map(::parse).getOrDefault(DEFAULT_IDS).ifEmpty { DEFAULT_IDS }

    fun entries(note: String = "OpenCode fallback"): List<ModelEntry> =
        DEFAULT_IDS.map { ModelEntry(it, note = note) }
}
