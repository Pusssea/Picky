package com.picky.domain

// Match whole directory segments only. Never hide source photos or restrict undo.
private val automaticFolders = setOf(
    "qq", "qqimages", "qq图片", "qq空间", "mobileqq", "com.tencent.mobileqq",
    "tencent", "wechat", "weixin", "微信", "com.tencent.mm", "qqzone",
    "bilibili", "bilibili下载", "哔哩哔哩", "tv.danmaku.bili", "com.bilibili.app.in",
    "douyin", "抖音", "xiaohongshu", "小红书", "weibo", "微博", "快手", "kuaishou",
    "screenshots", "screenshot", "屏幕截图", "截屏", "屏幕录制", "screenrecordings",
    "telegram", "telegramimages", "whatsapp", "whatsappimages", "instagram",
    "download", "downloads", "bluetooth", "cache", ".thumbnails"
)

data class Folder(val volume: String, val path: String) {
    val id = "$volume:$path"
    val name = path.trimEnd('/').substringAfterLast('/')
    // Documented read-only compatibility share. Match the whole root, not album names.
    val readOnlyShare = path.trimEnd('/').lowercase().let {
        it == "pictures/oh_pictures" || it.startsWith("pictures/oh_pictures/")
    }
    val movable = !readOnlyShare && path.substringBefore('/').lowercase() in setOf("pictures", "dcim") &&
        path.endsWith('/') && path.split('/').none { it == ".." || it == "." }

    val suggested = movable && path.split('/').none {
        it.lowercase().filterNot { ch -> ch == ' ' || ch == '_' || ch == '-' } in automaticFolders
    }

    // MediaStore has no user-created flag. Keep camera rolls and app inboxes eligible.
    val organized = suggested && path.count { it == '/' } > 1 &&
        path.lowercase() !in setOf("dcim/camera/", "pictures/camera/", "dcim/相机/", "pictures/相机/")

    fun accepts(source: Folder?) = source != null && source.movable && movable &&
        source.volume == volume && !source.path.equals(path, ignoreCase = true)
}

data class Transfer(val from: String, val to: String) {
    fun reverse() = Transfer(to, from)
}

/** Keep the centre reserved for temporary stars, even with an odd number of folders. */
class Targets(folders: List<Folder>) {
    private val side = (folders.size + 1) / 2
    val slots = folders.take(side) + listOf<Folder?>(null) + folders.drop(side)
    val units = 2 * side + 1
    fun weight(index: Int) = if (index == side) 1 + units - slots.size else 1
    fun nearest(fraction: Float): Folder? {
        var x = fraction.coerceIn(0f, 1f) * units
        slots.forEachIndexed { index, folder ->
            x -= weight(index)
            if (x < 0f) return folder
        }
        return slots.last()
    }
}

/** A new target is one directory under Pictures, never a user-supplied path. */
fun newAlbumFolder(volume: String, input: String): Folder? {
    val name = input.trim()
    if (name.isBlank() || name.startsWith('.') || name.endsWith('.') ||
        name.toByteArray().size > 180 || name.any { it.isISOControl() || it in "/\\:*?\"<>|" }) return null
    return Folder(volume, "Pictures/$name/").takeIf { it.suggested }
}

fun List<Photo>.canFileIn(target: Folder) = isNotEmpty() && target.suggested && all { target.accepts(it.folder) }
