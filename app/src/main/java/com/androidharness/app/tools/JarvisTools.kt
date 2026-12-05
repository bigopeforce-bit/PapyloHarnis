package com.androidharness.app.tools

import com.androidharness.app.agent.JarvisGuide
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonObject

class JarvisGuideTool : Tool {
    override val name: String = "jarvis_guide"
    override val description: String = "Returns the O2OAgent Jarvis/Live Mode guide: voice rules, safety rules, and how to use O2OAgent hands-free."
    override val isReadOnly: Boolean = true
    override val parametersSchema: JsonObject = buildJsonObject {
        put("type", "object")
        putJsonObject("properties") {}
    }

    override suspend fun execute(args: JsonObject, ctx: ToolContext): ToolResult {
        return ToolResult(ok = true, output = JarvisGuide.guide())
    }
}
