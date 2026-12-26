package com.lchristmann.dacapo.data

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.lchristmann.dacapo.domain.Difficulty
import com.lchristmann.dacapo.domain.InstrumentStyle
import com.lchristmann.dacapo.domain.LinkKind
import com.lchristmann.dacapo.domain.Status

@Entity(tableName = "instruments")
data class InstrumentEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val style: InstrumentStyle,
    val position: Int
)

@Entity(
    tableName = "collections",
    foreignKeys = [
        ForeignKey(InstrumentEntity::class, ["id"], ["instrumentId"], onDelete = ForeignKey.CASCADE)
    ],
    indices = [Index("instrumentId")]
)
data class CollectionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val instrumentId: Long,
    val name: String,
    val position: Int
)

@Entity(
    tableName = "pieces",
    foreignKeys = [
        ForeignKey(CollectionEntity::class, ["id"], ["collectionId"], onDelete = ForeignKey.CASCADE)
    ],
    indices = [Index("collectionId")]
)
data class PieceEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val collectionId: Long,
    val title: String,
    val artist: String,
    val arranger: String,
    val status: Status,
    val difficulty: Difficulty,
    val notes: String,
    val position: Int
)

@Entity(
    tableName = "links",
    foreignKeys = [ForeignKey(PieceEntity::class, ["id"], ["pieceId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index("pieceId")]
)
data class LinkEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val pieceId: Long,
    val url: String,
    val kind: LinkKind,
    val position: Int
)

@Entity(tableName = "setlists")
data class SetlistEntity(@PrimaryKey(autoGenerate = true) val id: Long = 0, val name: String, val position: Int)

@Entity(
    tableName = "setlist_pieces",
    primaryKeys = ["setlistId", "pieceId"],
    foreignKeys = [
        ForeignKey(SetlistEntity::class, ["id"], ["setlistId"], onDelete = ForeignKey.CASCADE),
        ForeignKey(PieceEntity::class, ["id"], ["pieceId"], onDelete = ForeignKey.CASCADE)
    ],
    indices = [Index("pieceId")]
)
data class SetlistPieceEntity(val setlistId: Long, val pieceId: Long, val position: Int)
