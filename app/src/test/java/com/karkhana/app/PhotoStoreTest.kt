package com.karkhana.app

import android.content.Context
import android.net.Uri
import androidx.test.core.app.ApplicationProvider
import com.karkhana.app.util.PhotoStore
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class PhotoStoreTest {

    private lateinit var context: Context

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        PhotoStore.photosDir(context).listFiles()?.forEach { it.delete() }
        PhotoStore.clearCache()
    }

    @Test
    fun totalPhotoBytesAndDeletePhotoWorkSafely() {
        PhotoStore.deletePhoto(context, null)
        PhotoStore.deletePhoto(context, "")
        PhotoStore.deletePhoto(context, "missing.jpg")
        assertEquals(0L, PhotoStore.totalPhotoBytes(context))

        val f = File(PhotoStore.photosDir(context), "a.jpg").apply { writeBytes(ByteArray(123)) }
        assertEquals(123L, PhotoStore.totalPhotoBytes(context))
        assertTrue(PhotoStore.resolveFile(context, "a.jpg")!!.exists())

        PhotoStore.deletePhoto(context, "a.jpg")
        assertNull(PhotoStore.resolveFile(context, "a.jpg"))
        assertTrue(!f.exists())
        assertEquals(0L, PhotoStore.totalPhotoBytes(context))
    }

    @Test
    fun resolveFileRejectsPathTraversal() {
        val secret = File(context.filesDir, "secret.txt").apply { writeText("top-secret") }
        try {
            val resolved = PhotoStore.resolveFile(context, "../secret.txt")
            assertNull("PhotoStore.resolveFile allowed path traversal outside photosDir!", resolved)
        } finally {
            secret.delete()
        }
    }

    @Test
    fun importAndCompressReturnsNullForCorruptFile() = runBlocking {
        val bad = File(context.cacheDir, "bad_img.jpg").apply { writeText("not an image") }
        val result = PhotoStore.importAndCompress(context, Uri.fromFile(bad), "test")
        assertNull(result)
    }
}
