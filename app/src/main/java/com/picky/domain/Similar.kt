package com.picky.domain

import kotlin.math.abs

/** A tiny RGB grid plus edge directions. No pixels are written to disk. */
class Signature(private val pixels: IntArray, private val aspect: Float) {
    init { require(pixels.size == 72) }
    private val light = pixels.map { (it.channel(16) * 3 + it.channel(8) * 6 + it.channel(0)) / 10 }
    val bucket = light.average().toInt() / 24

    private fun Int.channel(bits: Int) = (this shr bits) and 255

    fun similar(other: Signature): Boolean {
        if (abs(aspect / other.aspect - 1f) > .14f) return false
        var difference = 0
        var edges = 0
        for (i in pixels.indices) {
            val a = pixels[i]
            val b = other.pixels[i]
            difference += abs(a.channel(16) - b.channel(16)) +
                abs(a.channel(8) - b.channel(8)) + abs(a.channel(0) - b.channel(0))
            if (difference > 72 * 3 * 22) return false
            if (i % 9 != 0) {
                val x = light[i] - light[i-1]
                val y = other.light[i] - other.light[i-1]
                if (x * y <= 0 && abs(x - y) > 12 && ++edges > 10) return false
            }
        }
        return true
    }
}

class SimilarGroups {
    private class Cluster(val signature: Signature, first: Photo) {
        val photos = mutableListOf(first)
    }
    private val bins = mutableMapOf<Int, ArrayDeque<Cluster>>()
    private val groups = mutableListOf<List<Photo>>()

    fun add(photo: Photo, image: Signature) {
        for (key in image.bucket - 1..image.bucket + 1) {
            val candidates = bins[key] ?: continue
            val match = candidates.lastOrNull { it.signature.similar(image) } ?: continue
            match.photos.add(photo)
            if (match.photos.size == 2) groups.add(match.photos)
            if (match.photos.size == 9) candidates.remove(match)
            return
        }
        // Input is newest-first. Bound comparisons and memory for very large camera rolls.
        val bin = bins.getOrPut(image.bucket) { ArrayDeque() }
        if (bin.size >= 64) bin.removeFirst()
        bin.addLast(Cluster(image, photo))
    }

    fun result(): List<List<Photo>> = groups.map { it.toList() }

    /** Freeze only published matches. Singletons can still pair with a later batch. */
    fun drain(): List<List<Photo>> {
        if (groups.isEmpty()) return emptyList()
        val ready = result()
        groups.clear()
        bins.values.forEach { bin -> bin.removeAll { it.photos.size > 1 } }
        return ready
    }
}
