package com.dientuki.blaster.tags

// Spec 003, REQ-1 REQ-7
data class SongTags(
    val title: String?,
    val artists: List<String>,
    val albumArtists: List<String>,
    val album: String?,
    val track: Int?,
    val disc: Int?,
    val year: Int?,
    val genres: List<String>,
    val compilation: Boolean,
    val trackGainDb: Double?,
    val albumGainDb: Double?,
    val cover: Cover?,
)

data class OpusComments(val fields: List<TagField>, val headerBytes: Long)

data class TagField(val name: String, val values: List<String>)

class Cover(val mimeType: String, val bytes: ByteArray)
