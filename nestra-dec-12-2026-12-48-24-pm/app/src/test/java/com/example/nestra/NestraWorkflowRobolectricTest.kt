package com.example.nestra

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.nestra.backup.BackupManager
import com.example.nestra.data.database.NestraDatabase
import com.example.nestra.data.entities.DocumentEntity
import com.example.nestra.data.entities.ItemEntity
import com.example.nestra.data.entities.LocationEntity
import com.example.nestra.data.entities.ReminderEntity
import com.example.nestra.data.repository.NestraRepository
import com.example.nestra.domain.model.LocationDeleteStrategy
import com.example.nestra.qr.QrCodeManager
import com.example.nestra.search.SmartSearchEngine
import com.example.nestra.security.AppLockManager
import com.example.nestra.utils.FileStorageManager
import java.io.File
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class NestraWorkflowRobolectricTest {

    private lateinit var context: Context
    private lateinit var database: NestraDatabase
    private lateinit var fileStorage: FileStorageManager
    private lateinit var repository: NestraRepository
    private lateinit var searchEngine: SmartSearchEngine
    private lateinit var backupManager: BackupManager
    private lateinit var qrCodeManager: QrCodeManager
    private lateinit var appLockManager: AppLockManager

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        database = Room.inMemoryDatabaseBuilder(context, NestraDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        fileStorage = FileStorageManager(context)
        fileStorage.deleteAllUserFiles()
        repository = NestraRepository(database, fileStorage)
        searchEngine = SmartSearchEngine()
        backupManager = BackupManager(context, repository, fileStorage)
        qrCodeManager = QrCodeManager(context)
        appLockManager = AppLockManager(context)
    }

    @After
    fun tearDown() {
        database.close()
        fileStorage.deleteAllUserFiles()
    }

    @Test
    fun `complete passport workflow with hierarchy search edit move reminder backup restore and delete`(): Unit = runBlocking {
        repository.ensureDefaultCategories()

        assertEquals(0, repository.totalItemCount.first())
        assertEquals(0, repository.totalLocationCount.first())

        val bedroom = repository.createLocation("Bedroom", null, LocationEntity.TYPE_ROOM).getOrThrow()
        val topDrawer = repository.createLocation("Top Drawer", bedroom.id, LocationEntity.TYPE_DRAWER).getOrThrow()
        val blueFolder = repository.createLocation("Blue Folder", topDrawer.id, LocationEntity.TYPE_FOLDER).getOrThrow()

        val sampleBmp = Bitmap.createBitmap(120, 120, Bitmap.Config.ARGB_8888)
        val savedPhoto = fileStorage.saveBitmapAsItemPhoto(sampleBmp)
        assertTrue(File(savedPhoto.imagePath).exists())
        assertTrue(File(savedPhoto.thumbnailPath).exists())

        val docsCat = repository.addOrGetCategory("Documents & IDs")
        val passportId = repository.saveItem(
            ItemEntity(
                name = "Passport",
                description = "International biometric passport",
                imagePath = savedPhoto.imagePath,
                thumbnailPath = savedPhoto.thumbnailPath,
                categoryId = docsCat.id,
                locationId = blueFolder.id,
                roomName = "Bedroom",
                storageLocationName = "Top Drawer",
                containerName = "Blue Folder",
                tags = "Travel, ID, Official"
            )
        )

        val items = repository.allItemsWithDetails.first()
        val docs = repository.allDocuments.first()
        val locs = repository.locationNodes.first()

        val searchRes = searchEngine.search("Where is my passport?", items, docs, locs)
        assertEquals(1, searchRes.items.size)
        val hit = searchRes.items.first().details
        assertEquals("Passport", hit.item.name)
        assertEquals("Bedroom \u2192 Top Drawer \u2192 Blue Folder", hit.breadcrumb)
        assertEquals(savedPhoto.imagePath, hit.item.imagePath)

        val livingRoom = repository.createLocation("Living Room", null, LocationEntity.TYPE_ROOM).getOrThrow()
        val safeBox = repository.createLocation("Safe Box", livingRoom.id, LocationEntity.TYPE_BOX).getOrThrow()

        repository.saveItem(hit.item.copy(description = "Renewed 2026 passport", isFavorite = true))
        repository.moveItem(passportId, safeBox.id)
        val remId = repository.saveReminder(
            ReminderEntity(
                itemId = passportId,
                title = "Passport Renewal Check",
                reminderType = ReminderEntity.TYPE_CUSTOM,
                reminderDate = System.currentTimeMillis() + 86_400_000L
            )
        )
        assertTrue(remId > 0L)

        val updatedPassport = repository.observeItemDetails(passportId).first()
        assertNotNull(updatedPassport)
        assertEquals("Living Room \u2192 Safe Box", updatedPassport?.breadcrumb)
        assertTrue(updatedPassport?.item?.isFavorite == true)

        val docFile = fileStorage.saveDocumentBitmap(sampleBmp, "Warranty_Card")
        repository.saveDocument(
            DocumentEntity(
                title = "Washing Machine Warranty",
                filePath = docFile.filePath,
                mimeType = docFile.mimeType,
                category = DocumentEntity.CATEGORY_WARRANTY,
                extractedText = "Model WM-9000 Serial SN12345"
            )
        )

        val docSearch = searchEngine.search(
            "SN12345",
            repository.allItemsWithDetails.first(),
            repository.allDocuments.first(),
            repository.locationNodes.first()
        )
        assertEquals(1, docSearch.documents.size)

        val backupFile = File(context.cacheDir, "test_backup.nestra.zip")
        val backupUri = Uri.fromFile(backupFile)
        val exportSummary = backupManager.exportBackupToUri(backupUri).getOrThrow()
        assertEquals(1, exportSummary.itemCount)
        assertEquals(5, exportSummary.locationCount)
        assertEquals(1, exportSummary.documentCount)
        assertEquals(1, exportSummary.reminderCount)

        repository.deleteAllLocalData()
        assertEquals(0, repository.totalItemCount.first())
        assertEquals(0, repository.totalLocationCount.first())

        val inspected = backupManager.inspectBackup(backupUri).getOrThrow()
        assertEquals(1, inspected.itemCount)

        val restored = backupManager.restoreBackupFromUri(backupUri).getOrThrow()
        assertEquals(1, restored.itemCount)
        assertEquals(1, restored.documentCount)

        val restoredPassport = repository.observeItemDetails(passportId).first()
        assertNotNull(restoredPassport)
        assertEquals("Living Room \u2192 Safe Box", restoredPassport?.breadcrumb)
        assertNotNull(restoredPassport?.item?.imagePath)
        assertTrue(File(restoredPassport!!.item.imagePath!!).exists())

        repository.deleteItem(passportId)
        assertNull(repository.getItemById(passportId))
        backupFile.delete()
        Unit
    }

    @Test
    fun `hinglish natural language search and safe location deletion`(): Unit = runBlocking {
        repository.ensureDefaultCategories()
        val bedroom = repository.createLocation("Bedroom", null, LocationEntity.TYPE_ROOM).getOrThrow()
        val table = repository.createLocation("Study Table", bedroom.id, LocationEntity.TYPE_FURNITURE).getOrThrow()

        repository.saveItem(
            ItemEntity(
                name = "USB-C Charger",
                description = "Fast 65W charger",
                locationId = table.id,
                tags = "Charger, Electronics"
            )
        )
        repository.saveItem(
            ItemEntity(
                name = "Blue Headphones",
                description = "Wireless ANC",
                locationId = bedroom.id,
                tags = "Audio"
            )
        )

        val items = repository.allItemsWithDetails.first()
        val docs = repository.allDocuments.first()
        val locs = repository.locationNodes.first()

        val chargerHits = searchEngine.search("Mera charger kahan hai?", items, docs, locs)
        assertEquals(1, chargerHits.items.size)
        assertEquals("USB-C Charger", chargerHits.items.first().details.item.name)

        val headphoneHits = searchEngine.search("blue headphones", items, docs, locs)
        assertEquals(1, headphoneHits.items.size)

        repository.deleteLocationSafely(table.id, LocationDeleteStrategy.MOVE_TO_PARENT)
        val afterMove = repository.allItemsWithDetails.first()
        val movedCharger = afterMove.first { it.item.name == "USB-C Charger" }
        assertEquals(bedroom.id, movedCharger.item.locationId)
        assertEquals("Bedroom", movedCharger.breadcrumb)
    }

    @Test
    fun `qr generation lookup and salted pin verification`(): Unit = runBlocking {
        val box = repository.createLocation("Winter Box", null, LocationEntity.TYPE_BOX).getOrThrow()
        val qrBitmap = qrCodeManager.generateQrBitmap(box.qrCodeValue, 256)
        assertEquals(256, qrBitmap.width)
        val found = repository.getLocationByQr(box.qrCodeValue)
        assertEquals(box.id, found?.id)

        val (hash, salt) = appLockManager.createSaltedPinHash("2580")
        assertTrue(appLockManager.verifyPin("2580", hash, salt))
        assertFalse(appLockManager.verifyPin("1234", hash, salt))
    }

    @Test
    fun `search performance with 1000 items remains fast`(): Unit = runBlocking {
        val kitchen = repository.createLocation("Kitchen", null, LocationEntity.TYPE_ROOM).getOrThrow()
        val batch = (1..1000).map { idx ->
            ItemEntity(
                name = if (idx == 777) "Vintage Espresso Grinder" else "Storage Item #$idx",
                description = "Household item number $idx",
                locationId = kitchen.id,
                roomName = "Kitchen",
                tags = if (idx % 10 == 0) "Daily" else "Archive"
            )
        }
        database.itemDao().insertAll(batch)

        val items = repository.allItemsWithDetails.first()
        val docs = emptyList<DocumentEntity>()
        val locs = repository.locationNodes.first()

        val startNs = System.nanoTime()
        val hits = searchEngine.search("espresso grinder", items, docs, locs)
        val elapsedMs = (System.nanoTime() - startNs) / 1_000_000L

        assertEquals(1, hits.items.size)
        assertEquals("Vintage Espresso Grinder", hits.items.first().details.item.name)
        assertTrue("Expected fast search under 1000ms, took ${elapsedMs}ms", elapsedMs < 1000L)
    }
}
