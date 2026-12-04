package com.androidharness.app.agent

import com.androidharness.app.tools.ToolResult
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

/** Files, dependencies and backends may change between identical calls. */
internal fun immutableToolFailureHint(result: ToolResult): String? {
    if (result.ok) return null
    val text = result.output.trimStart()
    return if (listOf("Missing required argument:", "Invalid tool arguments:", "Unknown tool:").any {
        text.startsWith(it, ignoreCase = true)
    }) "Fix the tool name or arguments before retrying." else null
}

/** Actionable recovery hint appended to failed tool outputs; not cached as immutable. */
internal fun toolRecoveryHint(toolName: String, output: String): String {
    val text = output.lowercase()
    return when {
        toolName.startsWith("device_") && ("timed out" in text || "timeout" in text || "could not be verified" in text) ->
            "\n\n[Recovery] Check current state with device_screen before retrying. Do not claim the action succeeded."
        toolName.startsWith("device_") && ("permission" in text || "privileged shell" in text || "accessibility" in text) ->
            "\n\n[Recovery] Report the missing backend plainly; ask the user to enable Accessibility/Shizuku/Wireless ADB/root in Settings if needed."
        (toolName == "edit_file" || toolName == "multi_edit" || toolName == "apply_patch") && !output.startsWith("Missing required argument:", ignoreCase = true) ->
            "\n\n[Recovery] Re-read the affected file before retrying; the content may have changed."
        toolName == "read_file" && ("not found" in text || "no such file" in text) ->
            "\n\n[Recovery] Use list_dir/search_files to locate the correct path before retrying."
        toolName == "shell" && "command not found" in text ->
            "\n\n[Recovery] Check env_status/runtime availability and use an available Android-native alternative when possible."
        (toolName == "shell" || toolName == "git") && ("permission denied" in text || "operation not permitted" in text) ->
            "\n\n[Recovery] Check path/permissions and use an allowed workspace path or Android-native alternative."
        (toolName == "shell" || toolName == "git" || toolName.startsWith("device_")) && ("timed out" in text || "timeout" in text) ->
            "\n\n[Recovery] Inspect current state/logs before retrying; avoid repeating the same command unchanged."
        (toolName == "web_fetch" || toolName == "web_search") && ("api key" in text || "unauthorized" in text || "forbidden" in text || "401" in text || "403" in text) ->
            "\n\n[Recovery] Check Web search/provider settings or API key; use a different source if available."
        (toolName == "web_fetch" || toolName == "web_search") && ("timed out" in text || "timeout" in text || "unreachable" in text || "failed" in text || "rate limit" in text) ->
            "\n\n[Recovery] Check the URL/query/network and try a narrower query or different source if needed."
        else -> ""
    }
}

/**
 * A model that keeps sending `{}` to a tool with required parameters copies that
 * from its own history. Prefixed to the tool's own failure so the model learns which
 * fields to send; some tools accept `{}` despite their schema, so this never blocks.
 */
internal fun emptyArgumentsHint(toolName: String, argumentsJson: String, schema: JsonObject): String? {
    val args = argumentsJson.trim()
    val empty = args.isEmpty() || runCatching { (Json.parseToJsonElement(args) as? JsonObject)?.isEmpty() }.getOrNull() == true
    if (!empty) return null
    val required = (schema["required"] as? JsonArray)?.mapNotNull { (it as? JsonPrimitive)?.content?.takeIf(String::isNotBlank) }
    if (required.isNullOrEmpty()) return null
    return "$toolName received empty arguments ({}). " +
        "Put the values inside the call's arguments object, for example {\"${required.first()}\": ...}. " +
        "Required: ${required.joinToString(", ")}."
}
