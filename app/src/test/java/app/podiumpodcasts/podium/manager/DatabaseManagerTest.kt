package app.podiumpodcasts.podium.manager

import android.content.ContentResolver
import android.content.Context
import android.content.ContextWrapper
import android.net.Uri
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.InputStream
import java.lang.reflect.Field
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

class DatabaseManagerTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    @Test(timeout = 5000)
    fun restoreFromBackup_skipsUnexpectedZipEntriesWithoutInfiniteLoop_andCleansStaleJournals() {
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

        val context = createFakeContext(dbFile, zipBytes)
        val uri = createFakeUri()

        DatabaseManager.restoreFromBackup(context, uri)

        assertTrue("Restored database file should exist", dbFile.exists())
        assertArrayEquals(expectedDbBytes, dbFile.readBytes())
        assertFalse("Stale -wal file should be deleted", walFile.exists())
        assertFalse("Stale -shm file should be deleted", shmFile.exists())
        assertFalse("Unexpected zip entry must not be extracted", File(dbDir, "another-unknown-file").exists())
    }

    @Test(timeout = 5000)
    fun isRestoreFileValid_returnsTrueOnlyWhenDatabaseEntryExists() {
        val dbDir = tempFolder.newFolder("databases_valid")
        val dbFile = File(dbDir, DATABASE_NAME)

        val validZip = createZipBytes(
            "other.txt" to "hello".toByteArray(),
            DATABASE_NAME to "db".toByteArray()
        )
        val invalidZip = createZipBytes(
            "other.txt" to "hello".toByteArray(),
            "$DATABASE_NAME-wal" to "wal".toByteArray()
        )

        val uri = createFakeUri()
        assertTrue(DatabaseManager.isRestoreFileValid(createFakeContext(dbFile, validZip), uri))
        assertFalse(DatabaseManager.isRestoreFileValid(createFakeContext(dbFile, invalidZip), uri))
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

    private fun createFakeContext(dbFile: File, streamBytes: ByteArray): Context {
        val fakeResolver = allocateWithoutConstructor(FakeContentResolver::class.java).apply {
            bytes = streamBytes
        }
        return allocateWithoutConstructor(FakeContext::class.java).apply {
            databaseFile = dbFile
            resolver = fakeResolver
        }
    }

    private fun createFakeUri(): Uri {
        return allocateWithoutConstructor(FakeUri::class.java)
    }

    @Suppress("UNCHECKED_CAST")
    private fun <T> allocateWithoutConstructor(clazz: Class<T>): T {
        val unsafeClass = Class.forName("sun.misc.Unsafe")
        val field: Field = unsafeClass.getDeclaredField("theUnsafe")
        field.isAccessible = true
        val unsafe = field.get(null)
        val allocateInstance = unsafeClass.getMethod("allocateInstance", Class::class.java)
        return allocateInstance.invoke(unsafe, clazz) as T
    }

    private open class FakeContext : ContextWrapper(null) {
        lateinit var databaseFile: File
        lateinit var resolver: ContentResolver

        override fun getDatabasePath(name: String?): File = databaseFile
        override fun getContentResolver(): ContentResolver = resolver
    }

    private open class FakeContentResolver : ContentResolver(null) {
        lateinit var bytes: ByteArray

        override fun openInputStream(uri: Uri): InputStream {
            return ByteArrayInputStream(bytes)
        }
    }

    private open class FakeUri : Uri() {
        override fun isHierarchical(): Boolean = true
        override fun isRelative(): Boolean = false
        override fun getScheme(): String? = "content"
        override fun getSchemeSpecificPart(): String? = null
        override fun getEncodedSchemeSpecificPart(): String? = null
        override fun getAuthority(): String? = null
        override fun getEncodedAuthority(): String? = null
        override fun getUserInfo(): String? = null
        override fun getEncodedUserInfo(): String? = null
        override fun getHost(): String? = null
        override fun getPort(): Int = -1
        override fun getPath(): String? = null
        override fun getEncodedPath(): String? = null
        override fun getQuery(): String? = null
        override fun getEncodedQuery(): String? = null
        override fun getFragment(): String? = null
        override fun getEncodedFragment(): String? = null
        override fun getPathSegments(): MutableList<String> = mutableListOf()
        override fun getLastPathSegment(): String? = null
        override fun buildUpon(): Builder = throw UnsupportedOperationException()
        override fun toString(): String = "content://test/backup.podiumdb"
    }
}
