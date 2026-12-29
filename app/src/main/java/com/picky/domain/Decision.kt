package com.picky.domain

enum class Decision { REMOVE, FAVORITE, KEEP }

data class Photo(val id: Long, val uri: String, val month: Int = 0)
