package com.afn.sound.data

import androidx.room.Dao
import androidx.room.Database
import androidx.room.Delete
import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.RoomDatabase
import androidx.room.Update
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "tracks")
data class Track(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val videoId: String,
    val title: String,
    val artist: String,
    val genre: String,
    val durationSec: Int,
    val filePath: String,
    val coverPath: String?,
    val sizeBytes: Long,
    val addedAt: Long,
    val liked: Boolean = false,
)

/** Gênero que o usuário confirmou para um artista, reaproveitado nos próximos downloads. */
@Entity(tableName = "artist_genres")
data class ArtistGenre(
    @PrimaryKey val artist: String,
    val genre: String,
)

@Entity(tableName = "playlists")
data class Playlist(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val description: String,
    val createdAt: Long,
)

@Entity(tableName = "playlist_tracks", primaryKeys = ["playlistId", "trackId"])
data class PlaylistTrack(
    val playlistId: Long,
    val trackId: Long,
    val position: Int,
)

/** Playlist com a contagem de faixas e a capa da primeira, para as listas. */
data class PlaylistInfo(
    @Embedded val playlist: Playlist,
    val trackCount: Int,
    val coverPath: String?,
)

@Dao
interface TrackDao {
    @Query("SELECT * FROM tracks ORDER BY addedAt DESC")
    fun observeAll(): Flow<List<Track>>

    @Query("SELECT * FROM tracks WHERE videoId = :videoId LIMIT 1")
    suspend fun findByVideoId(videoId: String): Track?

    @Insert
    suspend fun insert(track: Track): Long

    @Update
    suspend fun update(track: Track)

    @Delete
    suspend fun delete(track: Track)

    @Query("UPDATE tracks SET liked = :liked WHERE id = :id")
    suspend fun setLiked(id: Long, liked: Boolean)

    @Query("SELECT genre FROM artist_genres WHERE artist = :artist")
    suspend fun genreFor(artist: String): String?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun rememberGenre(entry: ArtistGenre)

    @Query(
        """
        SELECT p.*,
            (SELECT COUNT(*) FROM playlist_tracks pt WHERE pt.playlistId = p.id) AS trackCount,
            (SELECT t.coverPath FROM tracks t INNER JOIN playlist_tracks pt2 ON pt2.trackId = t.id
             WHERE pt2.playlistId = p.id ORDER BY pt2.position LIMIT 1) AS coverPath
        FROM playlists p ORDER BY p.createdAt DESC
        """
    )
    fun observePlaylists(): Flow<List<PlaylistInfo>>

    @Query(
        """
        SELECT t.* FROM tracks t INNER JOIN playlist_tracks pt ON pt.trackId = t.id
        WHERE pt.playlistId = :playlistId ORDER BY pt.position
        """
    )
    fun observePlaylistTracks(playlistId: Long): Flow<List<Track>>

    @Insert
    suspend fun insertPlaylist(playlist: Playlist): Long

    @Query("DELETE FROM playlists WHERE id = :id")
    suspend fun deletePlaylistRow(id: Long)

    @Query("DELETE FROM playlist_tracks WHERE playlistId = :id")
    suspend fun clearPlaylist(id: Long)

    @Query("SELECT COALESCE(MAX(position), -1) FROM playlist_tracks WHERE playlistId = :id")
    suspend fun lastPosition(id: Long): Int

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun link(entry: PlaylistTrack)

    @Query("DELETE FROM playlist_tracks WHERE playlistId = :playlistId AND trackId = :trackId")
    suspend fun unlink(playlistId: Long, trackId: Long)

    @Query("DELETE FROM playlist_tracks WHERE trackId = :trackId")
    suspend fun unlinkEverywhere(trackId: Long)
}

/** Coloca a faixa no fim da playlist; se ela já estiver lá, não duplica. */
suspend fun TrackDao.addToPlaylist(playlistId: Long, trackId: Long) {
    link(PlaylistTrack(playlistId, trackId, lastPosition(playlistId) + 1))
}

suspend fun TrackDao.deletePlaylist(id: Long) {
    clearPlaylist(id)
    deletePlaylistRow(id)
}

val MIGRATION_1_2 = object : Migration(1, 2) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `playlists` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                "`name` TEXT NOT NULL, `description` TEXT NOT NULL, `createdAt` INTEGER NOT NULL)"
        )
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `playlist_tracks` (`playlistId` INTEGER NOT NULL, " +
                "`trackId` INTEGER NOT NULL, `position` INTEGER NOT NULL, PRIMARY KEY(`playlistId`, `trackId`))"
        )
    }
}

@Database(
    entities = [Track::class, ArtistGenre::class, Playlist::class, PlaylistTrack::class],
    version = 2,
    exportSchema = false,
)
abstract class AppDb : RoomDatabase() {
    abstract fun tracks(): TrackDao
}
