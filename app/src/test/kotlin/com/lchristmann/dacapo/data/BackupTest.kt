package com.lchristmann.dacapo.data

import com.lchristmann.dacapo.domain.LinkKind
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class BackupTest {
    private fun file(
        format: String = "dacapo-backup",
        version: Int = 2,
        secondId: Int = 2,
        setlist: String = "[2, 1]"
    ) = """
        {
          "format": "$format", "version": $version, "exportedAt": "2026-12-26T00:00:00Z", "unknown": true,
          "instruments": [{ "name": "Piano", "collections": [{ "name": "Classical", "pieces": [
            { "id": 1, "title": "One", "links": [{ "url": "https://youtu.be/x" }] },
            { "id": $secondId, "title": "Two" }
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
    fun `a file from Dacapo 1_0 is read without its dates and practice log`() {
        val sessions = """"sessions": [{ "at": "2026-12-21T17:00:00Z", "seconds": 1500 }]"""
        val title = """"title": "One""""
        val old = file(version = 1).replace(title, """$title, "addedAt": "2026-01-10T21:57:33Z", $sessions""")
        assertTrue("sessions" in old)
        assertEquals(Backup.decode(file()).instruments, Backup.decode(old).instruments)
        assertFalse("sessions" in Backup.decode(old).encode())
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
        assertEquals("Written by a newer version of Dacapo", problemWith(file(version = 3)))
        assertEquals("Two pieces share an id", problemWith(file(secondId = 1, setlist = "[1]")))
        assertEquals("A setlist refers to a missing piece", problemWith(file(setlist = "[3]")))
        assertEquals("A setlist repeats a piece", problemWith(file(setlist = "[1, 1]")))
    }
}
