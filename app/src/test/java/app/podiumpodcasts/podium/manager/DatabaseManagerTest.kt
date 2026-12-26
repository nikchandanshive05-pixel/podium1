package app.podiumpodcasts.podium.manager

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

class DatabaseManagerTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    @Test(timeout = 5000)
    fun restoreFromBackupStream_skipsUnexpectedZipEntriesWithoutInfiniteLoop_andCleansStaleJournals() {
        val dbDir = tempFolder.newFolder("databases")
        val dbFile = File(dbDir, DATABASE_NAME)
        val walFile = File(dbDir, "$DATABASE_NAME-wal")
        val shmFile = File(dbDir, "$DATABASE_NAME-shm")

        dbFile.writeText("old-db")
        walFile.writeText("stale-wal")
        shmFile.writeText("stale-shm")

        val expectedDbBytes = "restored-db-content".toByteArray()
        val zipBytes = createZipBytes(
            "unexpected/extra.txt" to "ignore-me".toByteArray(),
            "META-INF/MANIFEST.MF" to "manifest".toByteArray(),
            DATABASE_NAME to expectedDbBytes,
            "another-unknown-file" to "also-ignore".toByteArray()
        )

        DatabaseManager.restoreFromBackupStream(dbDir, ByteArrayInputStream(zipBytes))

        assertTrue("Restored database file should exist", dbFile.exists())
        assertArrayEquals(expectedDbBytes, dbFile.readBytes())
        assertFalse("Stale -wal file should be deleted", walFile.exists())
        assertFalse("Stale -shm file should be deleted", shmFile.exists())
        assertFalse("Unexpected zip entry must not be extracted", File(dbDir, "another-unknown-file").exists())
    }

    @Test(timeout = 5000)
    fun isRestoreStreamValid_returnsTrueOnlyWhenDatabaseEntryExists() {
        val validZip = createZipBytes(
            "other.txt" to "hello".toByteArray(),
            DATABASE_NAME to "db".toByteArray()
        )
        val invalidZip = createZipBytes(
            "other.txt" to "hello".toByteArray(),
            "$DATABASE_NAME-wal" to "wal".toByteArray()
        )

        assertTrue(DatabaseManager.isRestoreStreamValid(ByteArrayInputStream(validZip)))
        assertFalse(DatabaseManager.isRestoreStreamValid(ByteArrayInputStream(invalidZip)))
    }

    private fun createZipBytes(vararg entries: Pair<String, ByteArray>): ByteArray {
        val out = ByteArrayOutputStream()
        ZipOutputStream(out).use { zip ->
            entries.forEach { (name, data) ->
                zip.putNextEntry(ZipEntry(name))
                zip.write(data)
                zip.closeEntry()
            }
        }
        return out.toByteArray()
    }
}
