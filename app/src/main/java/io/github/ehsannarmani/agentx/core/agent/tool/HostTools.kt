package io.github.ehsannarmani.agentx.core.agent.tool

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.webkit.MimeTypeMap
import androidx.core.content.FileProvider
import io.github.ehsannarmani.agentx.core.linux.profile.RuntimeProfile
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.add
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import kotlinx.serialization.json.putJsonObject
import timber.log.Timber
import java.io.File

/**
 * Tool allowing the agent to open a file from the workspace on the user's Android device.
 * Automatically handles APK installation via Android Package Installer and view/share for images, PDFs, etc.
 */
class OpenFileTool(
    private val context: Context,
    private val json: Json
) : AgentTool {

    override val definition = ToolDefinition(
        name = "open_file",
        description = "Opens a workspace file on the user's host Android device. If the file is an Android APK (.apk), it launches the system Package Installer so the user can install the app. For images, PDFs, HTML, media, or documents, it opens the file in the default viewer or shares it.",
        parametersSchema = buildJsonObject {
            put("type", "object")
            putJsonObject("properties") {
                putJsonObject("path") {
                    put("type", "string")
                    put("description", "Relative or absolute path of the file to open (e.g. 'app/build/outputs/apk/debug/app-debug.apk', 'charts/stats.png', 'doc.pdf').")
                }
                putJsonObject("action") {
                    put("type", "string")
                    put("description", "Optional action to perform: 'view' to open with default viewer (default), 'install' to force APK installer, 'share' to open Android share sheet.")
                    putJsonArray("enum") {
                        add("view")
                        add("install")
                        add("share")
                    }
                }
            }
            putJsonArray("required") {
                add("path")
            }
        }
    )

    override suspend fun execute(argumentsJson: String, context: ToolExecutionContext): ToolExecutionResult = withContext(Dispatchers.IO) {
        val rootObj = try {
            json.parseToJsonElement(argumentsJson).jsonObject
        } catch (e: Exception) {
            return@withContext ToolExecutionResult.failure("Invalid arguments JSON: ${e.message}")
        }

        val rawPath = rootObj["path"]?.jsonPrimitive?.content
            ?: return@withContext ToolExecutionResult.failure("Missing 'path' parameter.")
        val requestedAction = rootObj["action"]?.jsonPrimitive?.content?.lowercase() ?: "view"

        val profile = context.runtimeManager.getActiveProfile() ?: RuntimeProfile.DEBIAN_ARM64
        val rootfsDir = context.filesystemManager.getRootfsDir(profile)

        val targetFile = resolveGuestFile(rootfsDir, rawPath, context.workingDirectory, context.workspace)
        if (!targetFile.exists()) {
            return@withContext ToolExecutionResult.failure("File does not exist: '$rawPath' (resolved path: '${targetFile.absolutePath}'). Make sure the build or file generation succeeded before opening.")
        }

        val isApk = targetFile.extension.equals("apk", ignoreCase = true)
        val effectiveAction = if (isApk && requestedAction == "view") "install" else requestedAction

        try {
            val contentUri = FileProvider.getUriForFile(
                this@OpenFileTool.context,
                "${this@OpenFileTool.context.packageName}.fileprovider",
                targetFile
            )

            when (effectiveAction) {
                "install" -> {
                    val installIntent = Intent(Intent.ACTION_VIEW).apply {
                        setDataAndType(contentUri, "application/vnd.android.package-archive")
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    }
                    this@OpenFileTool.context.startActivity(installIntent)
                    ToolExecutionResult.success("Successfully launched Android Package Installer for '${targetFile.name}'. The installation prompt is now active on the user's screen.")
                }
                "share" -> {
                    val mimeType = resolveMimeType(targetFile)
                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                        type = mimeType
                        putExtra(Intent.EXTRA_STREAM, contentUri)
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    }
                    val chooser = Intent.createChooser(shareIntent, "Share ${targetFile.name}").apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                    this@OpenFileTool.context.startActivity(chooser)
                    ToolExecutionResult.success("Opened Android Share Sheet for '${targetFile.name}'.")
                }
                else -> {
                    val mimeType = resolveMimeType(targetFile)
                    val viewIntent = Intent(Intent.ACTION_VIEW).apply {
                        setDataAndType(contentUri, mimeType)
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    }
                    this@OpenFileTool.context.startActivity(viewIntent)
                    ToolExecutionResult.success("Opened '${targetFile.name}' in host Android viewer (MIME type: $mimeType).")
                }
            }
        } catch (e: ActivityNotFoundException) {
            Timber.w(e, "ActivityNotFoundException when opening file: ${targetFile.name}")
            ToolExecutionResult.failure("No application found on the device to handle this file type (${targetFile.extension}) or action ($effectiveAction).")
        } catch (e: Exception) {
            Timber.e(e, "Failed to open file on host: ${targetFile.name}")
            ToolExecutionResult.failure("Failed to open file on host: ${e.message}")
        }
    }

    private fun resolveMimeType(file: File): String {
        val extension = file.extension.lowercase()
        return when (extension) {
            "apk" -> "application/vnd.android.package-archive"
            "png" -> "image/png"
            "jpg", "jpeg" -> "image/jpeg"
            "gif" -> "image/gif"
            "webp" -> "image/webp"
            "svg" -> "image/svg+xml"
            "pdf" -> "application/pdf"
            "html", "htm" -> "text/html"
            "txt" -> "text/plain"
            "json" -> "application/json"
            "mp4" -> "video/mp4"
            "mp3" -> "audio/mpeg"
            "wav" -> "audio/wav"
            "zip" -> "application/zip"
            else -> MimeTypeMap.getSingleton().getMimeTypeFromExtension(extension) ?: "*/*"
        }
    }
}

/**
 * Tool allowing the agent to open a URL in the user's default browser on their Android device.
 * Useful for opening local dev servers (http://localhost:3000) or documentation/links.
 */
class OpenUrlTool(
    private val context: Context,
    private val json: Json
) : AgentTool {

    override val definition = ToolDefinition(
        name = "open_url",
        description = "Opens a web URL in the user's default browser on their Android device. Use this whenever the user wants to preview a web application, open a local development server (e.g. 'http://localhost:3000', 'http://localhost:5173'), or visit a web link.",
        parametersSchema = buildJsonObject {
            put("type", "object")
            putJsonObject("properties") {
                putJsonObject("url") {
                    put("type", "string")
                    put("description", "The URL to open in the browser (e.g. 'http://localhost:3000' or 'https://github.com').")
                }
            }
            putJsonArray("required") {
                add("url")
            }
        }
    )

    override suspend fun execute(argumentsJson: String, context: ToolExecutionContext): ToolExecutionResult = withContext(Dispatchers.IO) {
        val rootObj = try {
            json.parseToJsonElement(argumentsJson).jsonObject
        } catch (e: Exception) {
            return@withContext ToolExecutionResult.failure("Invalid arguments JSON: ${e.message}")
        }

        val rawUrl = rootObj["url"]?.jsonPrimitive?.content
            ?: return@withContext ToolExecutionResult.failure("Missing 'url' parameter.")

        val effectiveUrl = if (!rawUrl.startsWith("http://", ignoreCase = true) && !rawUrl.startsWith("https://", ignoreCase = true)) {
            "http://$rawUrl"
        } else {
            rawUrl
        }

        try {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(effectiveUrl)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            this@OpenUrlTool.context.startActivity(intent)
            ToolExecutionResult.success("Successfully opened URL '$effectiveUrl' in the default Android browser.")
        } catch (e: ActivityNotFoundException) {
            Timber.w(e, "ActivityNotFoundException opening URL: $effectiveUrl")
            ToolExecutionResult.failure("No browser application found on the device to open URL '$effectiveUrl'.")
        } catch (e: Exception) {
            Timber.e(e, "Failed to open URL '$effectiveUrl': ${e.message}")
            ToolExecutionResult.failure("Failed to open URL: ${e.message}")
        }
    }
}
