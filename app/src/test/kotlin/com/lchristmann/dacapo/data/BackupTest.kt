package com.lchristmann.dacapo.data

import com.lchristmann.dacapo.domain.LinkKind
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class BackupTest {
    private fun file(
        format: String = "dacapo-backup",
        version: Int = 1,
        secondId: Int = 2,
        addedAt: String = "2026-01-10T21:57:33Z",
        setlist: String = "[2, 1]"
    ) = """
        {
          "format": "$format", "version": $version, "exportedAt": "2026-12-26T00:00:00Z", "unknown": true,
          "instruments": [{ "name": "Piano", "collections": [{ "name": "Classical", "pieces": [
            { "id": 1, "title": "One", "addedAt": "$addedAt", "links": [{ "url": "https://youtu.be/x" }] },
            { "id": $secondId, "title": "Two", "addedAt": "2026-01-10T21:57:33Z" }
          ] }] }],
          "setlists": [{ "name": "Evening", "pieces": $setlist }]
        }
    """.trimIndent()

    private fun problemWith(text: String) = assertThrows(InvalidBackupException::class.java) {
        Backup.decode(text)
    }.message

    @Test
    fun `fills in what a file from elsewhere leaves out`() {
        val piece = Backup.decode(file()).instruments.single().collections.single().pieces.first().toDomain(7)
        assertEquals(7, piece.collectionId)
        assertEquals(LinkKind.VIDEO, piece.links.single().kind)
    }

    @Test
    fun `survives a round trip`() {
        val backup = Backup.decode(file())
        assertEquals(backup, Backup.decode(backup.encode()))
    }

    @Test
    fun `the published demo file is valid`() {
        val demo = Backup.decode(File("../docs/demo.dacapo.json").readText())
        assertEquals(listOf("Piano", "Guitar", "Voice"), demo.instruments.map { it.name })
    }

    @Test
    fun `refuses unusable files with a reason`() {
        assertEquals("Not a Dacapo backup", problemWith("nonsense"))
        assertEquals("Not a Dacapo backup", problemWith("{}"))
        assertEquals("Not a Dacapo backup", problemWith(file(format = "other")))
        assertEquals("Written by a newer version of Dacapo", problemWith(file(version = 2)))
        assertEquals("Two pieces share an id", problemWith(file(secondId = 1, setlist = "[1]")))
        assertEquals("A setlist refers to a missing piece", problemWith(file(setlist = "[3]")))
        assertEquals("A setlist repeats a piece", problemWith(file(setlist = "[1, 1]")))
        assertEquals("A date is unreadable", problemWith(file(addedAt = "yesterday")))
    }
}
