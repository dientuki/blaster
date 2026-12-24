package com.dientuki.blaster

// Spec 005, REQ-3
data class FolderPath(val volume: String, val path: String) {
    fun overlaps(other: FolderPath): Boolean =
        volume == other.volume && parts().zip(other.parts()).all { (own, theirs) -> own == theirs }

    private fun parts(): List<String> = path.split('/').filter { it.isNotEmpty() }

    companion object {
        fun of(documentId: String) = FolderPath(documentId.substringBefore(':'), documentId.substringAfter(':', ""))
    }
}
