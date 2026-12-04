package com.example.data.model

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.Index
import androidx.room.Junction
import androidx.room.PrimaryKey
import androidx.room.Relation

@Entity(tableName = "tracks")
data class TrackEntity(
    @PrimaryKey val id: String,
    val title: String,
    val artist: String,
    val album: String,
    val genre: String,
    val durationMs: Long,
    val uriString: String,
    val artworkResName: String? = null,
    val artworkUriString: String? = null,
    val audioQualityLabel: String = "24-bit / 48 kHz Lossless",
    val bpm: Int = 92,
    val isFavorite: Boolean = false,
    val playCount: Int = 0,
    val lastPlayedAtMs: Long = 0L,
    val dateAddedMs: Long = System.currentTimeMillis(),
    val lyricsJson: String = "[]",
    val dominantColorArgb: Long = 0xFFFA2D48,
    val secondaryColorArgb: Long = 0xFF3E1E68,
    val isCurated: Boolean = false,
    val sourceType: String = "LOCAL", // LOCAL, YOUTUBE, STREAMING
    val externalVideoId: String? = null,
    val isOfflineAvailable: Boolean = true
)

@Entity(tableName = "playlists")
data class PlaylistEntity(
    @PrimaryKey val id: String,
    val name: String,
    val subtitle: String = "",
    val coverResName: String? = null,
    val coverUriString: String? = null,
    val createdAtMs: Long = System.currentTimeMillis(),
    val isCurated: Boolean = false
)

@Entity(
    tableName = "playlist_track_cross_ref",
    primaryKeys = ["playlistId", "trackId"],
    indices = [Index(value = ["trackId"])]
)
data class PlaylistTrackCrossRef(
    val playlistId: String,
    val trackId: String,
    val addedAtMs: Long = System.currentTimeMillis()
)

data class PlaylistWithTracks(
    @Embedded val playlist: PlaylistEntity,
    @Relation(
        parentColumn = "id",
        entityColumn = "id",
        associateBy = Junction(
            value = PlaylistTrackCrossRef::class,
            parentColumn = "playlistId",
            entityColumn = "trackId"
        )
    )
    val tracks: List<TrackEntity>
)
