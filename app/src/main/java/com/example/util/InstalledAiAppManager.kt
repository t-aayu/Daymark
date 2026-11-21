package com.example.util

import android.content.ClipData
import android.content.ClipboardManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.graphics.drawable.toBitmap

data class InstalledAiApp(
    val packageName: String,
    val displayName: String,
    val supportsDirectSend: Boolean,
    val sendActivityClassName: String?,
    val icon: ImageBitmap?
)

enum class PromptStylePreset(
    val displayName: String,
    val styleClause: String
) {
    EDITORIAL_PHOTO(
        displayName = "Editorial Photo",
        styleClause = "minimalist fine-art photography, dramatic atmospheric lighting, crisp detail"
    ),
    MINIMALIST(
        displayName = "Minimal Art",
        styleClause = "clean modern minimalist illustration, soft tonal gradients, serene composition"
    ),
    ANIME(
        displayName = "Anime Scenic",
        styleClause = "lush hand-painted anime landscape illustration, dreamy twilight clouds, warm cinematic glow"
    ),
    CINEMATIC_DARK(
        displayName = "Dark Cinema",
        styleClause = "moody dark cinematic aesthetic, deep shadows with subtle warm golden rim light"
    ),
    WATERCOLOR(
        displayName = "Watercolor",
        styleClause = "delicate textured watercolor painting, dreamy atmospheric washes, soft paper grain"
    ),
    ABSTRACT_3D(
        displayName = "3D Glass",
        styleClause = "sleek abstract 3D sculpted glass and light reflections, studio lighting, ultra clean"
    )
}

enum class AiLaunchOutcome {
    LAUNCHED_WITH_DIRECT_PROMPT,
    LAUNCHED_WITH_CLIPBOARD,
    FAILED
}

object InstalledAiAppManager {

    private data class KnownAiPackage(
        val packageName: String,
        val fallbackName: String
    )

    // Curated list of popular Android AI assistant & image generator apps
    private val knownAiPackages = listOf(
        KnownAiPackage("com.google.android.apps.bard", "Google Gemini"),
        KnownAiPackage("com.openai.chatgpt", "ChatGPT"),
        KnownAiPackage("com.microsoft.copilot", "Microsoft Copilot"),
        KnownAiPackage("ai.perplexity.app.android", "Perplexity"),
        KnownAiPackage("com.anthropic.claude", "Claude"),
        KnownAiPackage("ai.x.grok", "Grok"),
        KnownAiPackage("com.meta.ai", "Meta AI"),
        KnownAiPackage("com.deepseek.chat", "DeepSeek"),
        KnownAiPackage("com.poe.android", "Poe"),
        KnownAiPackage("com.vyroai.aiart", "Imagine AI"),
        KnownAiPackage("ai.leonardo.app", "Leonardo.Ai"),
        KnownAiPackage("com.womboai.wombodream", "Dream by WOMBO"),
        KnownAiPackage("com.microsoft.bing", "Bing Image Creator"),
        KnownAiPackage("com.adobe.spark.post", "Adobe Express"),
        KnownAiPackage("com.canva.editor", "Canva")
    )

    // Keywords to automatically detect additional installed AI apps that support ACTION_SEND text/plain
    private val aiDiscoveryKeywords = listOf(
        "gemini", "chatgpt", "openai", "copilot", "perplexity", "claude",
        "grok", "deepseek", "midjourney", "leonardo", "firefly", "ideogram",
        "wombo", "imagine", "ai art", "image gen", "diffusion", "meta ai", "poe"
    )

    fun buildWallpaperPrompt(
        eventTitle: String,
        style: PromptStylePreset
    ): String {
        val cleanSubject = eventTitle.trim().ifEmpty { "a memorable upcoming milestone" }
        return "Generate a vertical 9:16 smartphone wallpaper inspired by \"$cleanSubject\". " +
            "Style: ${style.styleClause}. " +
            "Leave generous calm negative space in the upper half for countdown typography. " +
            "High resolution, no text, no letters, no watermarks."
    }

    fun findInstalledAiApps(context: Context): List<InstalledAiApp> {
        val pm = context.packageManager
        val selfPkg = context.packageName

        // Map of packageName -> resolved ACTION_SEND activity class name
        val sendIntent = Intent(Intent.ACTION_SEND).apply { type = "text/plain" }
        val sendActivities = queryActivitiesCompat(pm, sendIntent)
        val sendMap = mutableMapOf<String, String>()
        sendActivities.forEach { resolveInfo ->
            val pkg = resolveInfo.activityInfo?.packageName ?: return@forEach
            val cls = resolveInfo.activityInfo?.name ?: return@forEach
            if (!sendMap.containsKey(pkg)) {
                sendMap[pkg] = cls
            }
        }

        val discovered = LinkedHashMap<String, InstalledAiApp>()

        // 1. Check all curated known AI packages declared in <queries>
        for (known in knownAiPackages) {
            if (known.packageName == selfPkg) continue
            val appInfo = getAppInfoOrNull(pm, known.packageName) ?: continue
            val label = runCatching { pm.getApplicationLabel(appInfo).toString() }
                .getOrNull()?.takeIf { it.isNotBlank() } ?: known.fallbackName
            val sendCls = sendMap[known.packageName]
            val canLaunch = sendCls != null || pm.getLaunchIntentForPackage(known.packageName) != null
            if (!canLaunch) continue

            discovered[known.packageName] = InstalledAiApp(
                packageName = known.packageName,
                displayName = label,
                supportsDirectSend = sendCls != null,
                sendActivityClassName = sendCls,
                icon = loadIconBitmap(pm, known.packageName)
            )
        }

        // 2. Also surface any other installed AI apps that accept text prompts via ACTION_SEND
        for (resolveInfo in sendActivities) {
            val activityInfo = resolveInfo.activityInfo ?: continue
            val pkg = activityInfo.packageName ?: continue
            if (pkg == selfPkg || discovered.containsKey(pkg)) continue

            val appLabel = runCatching {
                resolveInfo.loadLabel(pm).toString()
            }.getOrDefault("")
            val searchable = "$pkg $appLabel".lowercase()
            if (aiDiscoveryKeywords.any { keyword -> searchable.contains(keyword) }) {
                val appInfo = getAppInfoOrNull(pm, pkg)
                val cleanName = appInfo?.let {
                    runCatching { pm.getApplicationLabel(it).toString() }.getOrNull()
                }?.takeIf { it.isNotBlank() } ?: appLabel.ifBlank { pkg }

                discovered[pkg] = InstalledAiApp(
                    packageName = pkg,
                    displayName = cleanName,
                    supportsDirectSend = true,
                    sendActivityClassName = activityInfo.name,
                    icon = loadIconBitmap(pm, pkg)
                )
            }
        }

        return discovered.values.toList()
    }

    fun copyPromptToClipboard(context: Context, prompt: String) {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return
        clipboard.setPrimaryClip(ClipData.newPlainText("Daymark Image Prompt", prompt))
    }

    /**
     * Copies the prompt to clipboard for guaranteed availability, then launches the target AI app
     * using ACTION_SEND (text/plain) when supported so the prompt pre-fills inside the AI app,
     * falling back cleanly to the app's launcher Intent.
     */
    fun launchAiAppWithPrompt(
        context: Context,
        app: InstalledAiApp,
        prompt: String
    ): AiLaunchOutcome {
        val trimmedPrompt = prompt.trim()
        copyPromptToClipboard(context, trimmedPrompt)

        if (app.supportsDirectSend) {
            val directIntent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_TEXT, trimmedPrompt)
                putExtra(Intent.EXTRA_SUBJECT, "Generate Wallpaper Image")
                setPackage(app.packageName)
                if (!app.sendActivityClassName.isNullOrBlank()) {
                    component = ComponentName(app.packageName, app.sendActivityClassName)
                }
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            val started = runCatching { context.startActivity(directIntent) }.isSuccess
            if (started) return AiLaunchOutcome.LAUNCHED_WITH_DIRECT_PROMPT
        }

        val launchIntent = context.packageManager.getLaunchIntentForPackage(app.packageName)?.apply {
            putExtra(Intent.EXTRA_TEXT, trimmedPrompt)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        if (launchIntent != null && runCatching { context.startActivity(launchIntent) }.isSuccess) {
            return AiLaunchOutcome.LAUNCHED_WITH_CLIPBOARD
        }

        return AiLaunchOutcome.FAILED
    }

    /**
     * Opens the native Android share/send chooser with the image generation prompt so the user
     * can route it to ANY AI model/app installed on their device.
     */
    fun launchAnyAppChooser(context: Context, prompt: String): Boolean {
        val trimmedPrompt = prompt.trim()
        copyPromptToClipboard(context, trimmedPrompt)
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, trimmedPrompt)
            putExtra(Intent.EXTRA_SUBJECT, "Generate Wallpaper Image")
        }
        val chooser = Intent.createChooser(sendIntent, "Send image prompt to AI app").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return runCatching { context.startActivity(chooser) }.isSuccess
    }

    private fun queryActivitiesCompat(pm: PackageManager, intent: Intent) =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.queryIntentActivities(intent, PackageManager.ResolveInfoFlags.of(0L))
        } else {
            @Suppress("DEPRECATION")
            pm.queryIntentActivities(intent, 0)
        }

    private fun getAppInfoOrNull(pm: PackageManager, packageName: String) = runCatching {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.getApplicationInfo(packageName, PackageManager.ApplicationInfoFlags.of(0L))
        } else {
            @Suppress("DEPRECATION")
            pm.getApplicationInfo(packageName, 0)
        }
    }.getOrNull()

    private fun loadIconBitmap(pm: PackageManager, packageName: String): ImageBitmap? = runCatching {
        pm.getApplicationIcon(packageName).toBitmap(width = 96, height = 96).asImageBitmap()
    }.getOrNull()
}
