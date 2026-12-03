package com.androidharness.app.tools

import android.content.Context
import android.content.Intent
import android.net.Uri
import kotlinx.coroutines.delay
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonPrimitive

private fun shellQuoteArg(value: String): String = "'" + value.replace("'", "'\\''") + "'"

/** Waits for the device UI to settle or for a fixed delay. */
class DeviceWaitTool(
    private val router: com.androidharness.app.data.env.ShellTierRouter,
    private val shell: DeviceShell = DeviceShell(router),
    private val accessibility: () -> O2oAccessibilityService? = { O2oAccessibilityService.instance },
) : Tool {
    override val name = "device_wait"
    override val description =
        "Wait on the real device: either pause for a fixed time, or wait until the screen text changes. " +
            "Use after taps, app launches, navigation or typing when the UI needs time to settle. " +
            "Prefer waiting for text/settle over guessing long fixed delays."
    override val parametersSchema = Schema.obj(
        mapOf(
            "ms" to Schema.integer("Fixed wait in milliseconds; default 1000, max 15000."),
            "for_text" to Schema.string("Optional: wait until this text appears on screen (case-insensitive)."),
            "gone_text" to Schema.string("Optional: wait until this text disappears from screen (case-insensitive)."),
            "timeout_ms" to Schema.integer("Max wait when using for_text/gone_text; default 8000, max 30000."),
        ),
    )
    override val isReadOnly = true
    override fun isAvailable(ctx: ToolContext) = ctx.workspace !is com.androidharness.app.workspace.SshFs

    override suspend fun execute(args: JsonObject, ctx: ToolContext): ToolResult {
        val forText = args["for_text"]?.jsonPrimitive?.content?.trim()?.takeIf { it.isNotEmpty() }
        val goneText = args["gone_text"]?.jsonPrimitive?.content?.trim()?.takeIf { it.isNotEmpty() }
        if (forText == null && goneText == null) {
            val ms = (args["ms"]?.jsonPrimitive?.intOrNull ?: 1000).coerceIn(0, 15_000)
            delay(ms.toLong())
            return ToolResult(true, "Waited ${ms}ms.")
        }
        val timeout = (args["timeout_ms"]?.jsonPrimitive?.intOrNull ?: 8000).coerceIn(500, 30_000)
        val deadline = System.currentTimeMillis() + timeout
        var last = ""
        while (System.currentTimeMillis() < deadline) {
            val screen = readScreenText(shell)
            last = screen.take(4000)
            val has = forText?.let { screen.contains(it, ignoreCase = true) } ?: true
            val gone = goneText?.let { !screen.contains(it, ignoreCase = true) } ?: true
            if (has && gone) {
                val msg = buildString {
                    append("Condition met")
                    if (forText != null) append("; found \"$forText\"")
                    if (goneText != null) append("; \"$goneText\" gone")
                    append(".")
                }
                return ToolResult(true, msg)
            }
            delay(500)
        }
        return ToolResult(false, buildString {
            append("Timed out after ${timeout}ms")
            if (forText != null) append(" waiting for \"$forText\"")
            if (goneText != null) append(" waiting for \"$goneText\" to disappear")
            append(". Last screen excerpt:\n").append(last.take(1500))
        })
    }

    private suspend fun readScreenText(shell: DeviceShell): String {
        accessibility()?.let { service ->
            runCatching { service.readScreen(250) }.getOrNull()?.let { return it }
        }
        return try {
            val dump = "/data/local/tmp/.o2o-wait-${java.util.UUID.randomUUID()}.xml"
            val cmd = "/system/bin/sh -c " + shellQuoteArg(
                "/system/bin/uiautomator dump ${shellQuoteArg(dump)} >/dev/null 2>&1; /system/bin/cat ${shellQuoteArg(dump)}; /system/bin/rm -f ${shellQuoteArg(dump)}"
            )
            val result = shell.run(cmd, timeoutMs = 20_000, maxOutput = 300_000)
            result.output
        } catch (_: Exception) {
            ""
        }
    }
}

/** Finds text on the current screen by scrolling and returns its coordinates. */
class DeviceFindTool(
    private val router: com.androidharness.app.data.env.ShellTierRouter,
    private val shell: DeviceShell = DeviceShell(router),
    private val accessibility: () -> O2oAccessibilityService? = { O2oAccessibilityService.instance },
) : Tool {
    override val name = "device_find"
    override val description =
        "Find visible text on the current phone screen. Returns the matching element and @x,y coordinates from " +
            "device_screen. Optionally scrolls up/down to search. Use before tapping when you know the label but not the coordinates."
    override val parametersSchema = Schema.obj(
        mapOf(
            "text" to Schema.string("Required: text to find (case-insensitive substring match)."),
            "direction" to Schema.string("Optional: up, down, left, or right to scroll while searching."),
            "max_scrolls" to Schema.integer("Scroll attempts when direction is set; default 5, max 15."),
        ),
        required = listOf("text"),
    )
    override val isReadOnly = true
    override fun isAvailable(ctx: ToolContext) = ctx.workspace !is com.androidharness.app.workspace.SshFs

    override suspend fun execute(args: JsonObject, ctx: ToolContext): ToolResult {
        val needle = args["text"]?.jsonPrimitive?.content?.trim()?.takeIf { it.isNotEmpty() }
            ?: throw ToolFailure("Missing required argument: text")
        val direction = args["direction"]?.jsonPrimitive?.content?.trim()?.lowercase()
        val maxScrolls = (args["max_scrolls"]?.jsonPrimitive?.intOrNull ?: 5).coerceIn(0, 15)
        var scrolls = 0
        var lastListing = ""
        while (true) {
            val listing = readScreen(shell)
            lastListing = listing
            val matchLine = listing.lineSequence().firstOrNull { line ->
                line.contains(needle, ignoreCase = true) && line.trimStart().startsWith("[")
            }
            if (matchLine != null) {
                return ToolResult(true, "Found \"$needle\":\n$matchLine\n\nUse device_input tap with the @x,y coordinate.")
            }
            if (direction == null || scrolls >= maxScrolls) break
            val (sx, sy, ex, ey) = when (direction) {
                "down" -> listOf(540, 1600, 540, 600)
                "up" -> listOf(540, 600, 540, 1600)
                "left" -> listOf(900, 1200, 180, 1200)
                "right" -> listOf(180, 1200, 900, 1200)
                else -> break
            }
            runCatching { shell.run("/system/bin/input swipe $sx $sy $ex $ey 350", timeoutMs = 10_000, maxOutput = 1_000) }
            delay(450)
            scrolls++
        }
        return ToolResult(false, "Could not find \"$needle\" on screen" +
            (if (direction != null) " after $scrolls scroll(s) $direction" else "") +
            ".\nLast screen:\n${lastListing.take(2500)}")
    }

    private suspend fun readScreen(shell: DeviceShell): String {
        accessibility()?.let { service ->
            runCatching { service.readScreen(300) }.getOrNull()?.let { return it }
        }
        return try {
            val dump = "/data/local/tmp/.o2o-find-${java.util.UUID.randomUUID()}.xml"
            val cmd = "/system/bin/sh -c " + shellQuoteArg(
                "/system/bin/uiautomator dump ${shellQuoteArg(dump)} >/dev/null 2>&1; /system/bin/cat ${shellQuoteArg(dump)}; /system/bin/rm -f ${shellQuoteArg(dump)}"
            )
            ScreenXmlParser.parse(shell.run(cmd, timeoutMs = 20_000, maxOutput = 300_000).output)
        } catch (_: Exception) { "" }
    }
}

/** Opens a URL or deep link on the device. */
class DeviceOpenUrlTool(
    private val context: Context,
) : Tool {
    override val name = "device_open_url"
    override val description =
        "Open a URL or deep link on the phone (https://, tel:, mailto:, geo:, intent: where supported). " +
            "Uses Android's normal handler; nothing is sent by just opening a link. " +
            "Use for web pages, maps, dialer drafts, email drafts, or app deep links. " +
            "Call device_screen after to see what opened."
    override val parametersSchema = Schema.obj(
        mapOf("url" to Schema.string("Required: URL or deep link to open.")),
        required = listOf("url"),
    )
    override val isReadOnly = false
    override fun isAvailable(ctx: ToolContext) = ctx.workspace !is com.androidharness.app.workspace.SshFs

    override suspend fun execute(args: JsonObject, ctx: ToolContext): ToolResult {
        val url = args["url"]?.jsonPrimitive?.content?.trim().orEmpty()
        if (url.isBlank()) throw ToolFailure("Missing required argument: url")
        if (url.any { it.isISOControl() }) throw ToolFailure("url contains control characters.")
        val uri = try { Uri.parse(url) } catch (e: Exception) { throw ToolFailure("Invalid URL: ${e.message}") }
        val scheme = uri.scheme?.lowercase().orEmpty()
        if (scheme !in setOf("http", "https", "tel", "mailto", "geo", "smsto", "sms", "market", "intent")) {
            throw ToolFailure("Unsupported URL scheme: $scheme")
        }
        val intent = Intent(Intent.ACTION_VIEW, uri).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return try {
            context.startActivity(intent)
            ToolResult(true, "Opened $url. Call device_screen to see the result.")
        } catch (e: Exception) {
            ToolResult(false, "Could not open URL: ${e.message}")
        }
    }
}

/** Lists launchable apps on the device. */
class DeviceAppsTool(
    private val context: Context,
) : Tool {
    override val name = "device_apps"
    override val description =
        "List launchable apps installed on the phone, with name and package. " +
            "Use to find the right package for device_input open_app, or to see what's installed. " +
            "Optionally filter by name/package substring."
    override val parametersSchema = Schema.obj(
        mapOf(
            "filter" to Schema.string("Optional substring to filter by app name or package (case-insensitive)."),
            "limit" to Schema.integer("Max apps to return; default 80, max 200."),
        ),
    )
    override val isReadOnly = true
    override fun isAvailable(ctx: ToolContext) = ctx.workspace !is com.androidharness.app.workspace.SshFs

    override suspend fun execute(args: JsonObject, ctx: ToolContext): ToolResult {
        val filter = args["filter"]?.jsonPrimitive?.content?.trim().orEmpty()
        val limit = (args["limit"]?.jsonPrimitive?.intOrNull ?: 80).coerceIn(1, 200)
        val pm = context.packageManager
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val apps = runCatching { pm.queryIntentActivities(intent, 0) }.getOrDefault(emptyList())
            .mapNotNull { ri ->
                val pkg = ri.activityInfo?.packageName ?: return@mapNotNull null
                val label = runCatching { ri.loadLabel(pm)?.toString() }.getOrNull().orEmpty().ifBlank { pkg }
                label to pkg
            }
            .distinctBy { it.second }
            .sortedBy { it.first.lowercase() }
            .filter { filter.isBlank() || it.first.contains(filter, true) || it.second.contains(filter, true) }
        if (apps.isEmpty()) return ToolResult(true, if (filter.isBlank()) "No launchable apps found." else "No apps match \"$filter\".")
        val shown = apps.take(limit)
        val text = buildString {
            appendLine("Launchable apps${if (filter.isNotBlank()) " matching \"$filter\"" else ""} (${shown.size}${if (apps.size > limit) "/${apps.size}" else ""}):")
            shown.forEach { (label, pkg) -> appendLine("- $label ($pkg)") }
            if (apps.size > limit) appendLine("... ${apps.size - limit} more; narrow with filter.")
        }.trim()
        return ToolResult(true, text)
    }
}
