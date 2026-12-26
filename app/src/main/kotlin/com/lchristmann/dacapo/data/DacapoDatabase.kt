package com.lchristmann.dacapo.data

import androidx.room.Dao
import androidx.room.Database
import androidx.room.Insert
import androidx.room.Query
import androidx.room.RoomDatabase
import androidx.room.TypeConverter
import androidx.room.TypeConverters
import com.lchristmann.dacapo.domain.Difficulty
import com.lchristmann.dacapo.domain.InstrumentStyle
import com.lchristmann.dacapo.domain.Status
import java.time.Instant
import kotlinx.coroutines.flow.Flow

@Database(
    version = 1,
    entities = [
        InstrumentEntity::class,
        CollectionEntity::class,
        PieceEntity::class,
        LinkEntity::class,
        SessionEntity::class,
        SetlistEntity::class,
        SetlistPieceEntity::class
    ]
)
@TypeConverters(Converters::class)
abstract class DacapoDatabase : RoomDatabase() {
    abstract fun dao(): LibraryDao
}

class Converters {
    @TypeConverter
    fun toInstant(millis: Long): Instant = Instant.ofEpochMilli(millis)

    @TypeConverter
    fun toMillis(instant: Instant): Long = instant.toEpochMilli()
}

@Dao
interface LibraryDao {
    @Query("SELECT * FROM instruments ORDER BY position, id")
    fun instruments(): Flow<List<InstrumentEntity>>

    @Query("SELECT * FROM collections ORDER BY position, id")
    fun collections(): Flow<List<CollectionEntity>>

    @Query("SELECT * FROM pieces ORDER BY position, id")
    fun pieces(): Flow<List<PieceEntity>>

    @Query("SELECT * FROM links ORDER BY position, id")
    fun links(): Flow<List<LinkEntity>>

    @Query("SELECT * FROM practice_sessions ORDER BY at DESC, id DESC")
    fun sessions(): Flow<List<SessionEntity>>

    @Query("SELECT * FROM setlists ORDER BY position, id")
    fun setlists(): Flow<List<SetlistEntity>>

    @Query("SELECT * FROM setlist_pieces ORDER BY position")
    fun setlistPieces(): Flow<List<SetlistPieceEntity>>

    @Insert
    suspend fun insert(instrument: InstrumentEntity): Long

    @Insert
    suspend fun insert(collection: CollectionEntity): Long

    @Insert
    suspend fun insert(piece: PieceEntity): Long

    @Insert
    suspend fun insertLinks(links: List<LinkEntity>)

    @Insert
    suspend fun insert(session: SessionEntity): Long

    @Insert
    suspend fun insert(setlist: SetlistEntity): Long

    @Insert
    suspend fun insertSetlistPieces(pieces: List<SetlistPieceEntity>)

    @Query("SELECT COALESCE(MAX(position), -1) + 1 FROM instruments")
    suspend fun nextInstrumentPosition(): Int

    @Query("SELECT COALESCE(MAX(position), -1) + 1 FROM collections WHERE instrumentId = :instrumentId")
    suspend fun nextCollectionPosition(instrumentId: Long): Int

    @Query("SELECT COALESCE(MAX(position), -1) + 1 FROM pieces WHERE collectionId = :collectionId")
    suspend fun nextPiecePosition(collectionId: Long): Int

    @Query("SELECT COALESCE(MAX(position), -1) + 1 FROM setlists")
    suspend fun nextSetlistPosition(): Int

    @Query("UPDATE instruments SET name = :name, style = :style WHERE id = :id")
    suspend fun updateInstrument(id: Long, name: String, style: InstrumentStyle)

    @Query("UPDATE collections SET name = :name WHERE id = :id")
    suspend fun renameCollection(id: Long, name: String)

    @Query("UPDATE setlists SET name = :name WHERE id = :id")
    suspend fun renameSetlist(id: Long, name: String)

    @Query(
        "UPDATE pieces SET title = :title, artist = :artist, arranger = :arranger, status = :status, " +
            "difficulty = :difficulty, notes = :notes WHERE id = :id"
    )
    suspend fun updatePiece(
        id: Long,
        title: String,
        artist: String,
        arranger: String,
        status: Status,
        difficulty: Difficulty,
        notes: String
    )

    @Query("SELECT collectionId FROM pieces WHERE id = :id")
    suspend fun collectionOf(id: Long): Long?

    @Query("SELECT url FROM links WHERE pieceId = :pieceId")
    suspend fun urlsOf(pieceId: Long): List<String>

    @Query("UPDATE pieces SET status = :status WHERE id = :id")
    suspend fun setStatus(id: Long, status: Status)

    @Query("UPDATE instruments SET position = :position WHERE id = :id")
    suspend fun placeInstrument(id: Long, position: Int)

    @Query("UPDATE collections SET position = :position WHERE id = :id")
    suspend fun placeCollection(id: Long, position: Int)

    @Query("UPDATE pieces SET collectionId = :collectionId, position = :position WHERE id = :id")
    suspend fun placePiece(id: Long, collectionId: Long, position: Int)

    @Query("UPDATE setlists SET position = :position WHERE id = :id")
    suspend fun placeSetlist(id: Long, position: Int)

    @Query("DELETE FROM instruments WHERE id = :id")
    suspend fun deleteInstrument(id: Long)

    @Query("DELETE FROM collections WHERE id = :id")
    suspend fun deleteCollection(id: Long)

    @Query("DELETE FROM pieces WHERE id = :id")
    suspend fun deletePiece(id: Long)

    @Query("DELETE FROM links WHERE pieceId = :pieceId")
    suspend fun deleteLinksOf(pieceId: Long)

    @Query("DELETE FROM practice_sessions WHERE id = :id")
    suspend fun deleteSession(id: Long)

    @Query("DELETE FROM setlists WHERE id = :id")
    suspend fun deleteSetlist(id: Long)

    @Query("DELETE FROM setlist_pieces WHERE setlistId = :setlistId")
    suspend fun clearSetlist(setlistId: Long)

    @Query("DELETE FROM instruments")
    suspend fun deleteAllInstruments()

    @Query("DELETE FROM setlists")
    suspend fun deleteAllSetlists()
}
