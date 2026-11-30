package com.reisarthurdev.fichamaker

import android.app.Application
import com.reisarthurdev.fichamaker.data.room.RoomManager
import com.reisarthurdev.fichamaker.data.storage.AppSettings
import com.reisarthurdev.fichamaker.data.storage.CharacterRepository
import com.reisarthurdev.fichamaker.data.storage.CharacterTransfer
import com.reisarthurdev.fichamaker.data.storage.PhotoStorage
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import java.io.File

/** Injeção de dependência manual: um único repositório e armazenamento de fotos para o app inteiro. */
class FichaApp : Application() {
    lateinit var photos: PhotoStorage
        private set
    lateinit var repository: CharacterRepository
        private set
    lateinit var transfer: CharacterTransfer
        private set
    lateinit var rooms: RoomManager
        private set
    lateinit var settings: AppSettings
        private set

    override fun onCreate() {
        super.onCreate()
        settings = AppSettings(this)
        photos = PhotoStorage(this)
        repository = CharacterRepository(
            dir = File(filesDir, "characters"),
            photos = photos,
            scope = CoroutineScope(SupervisorJob()),
        )
        transfer = CharacterTransfer(photos)
        rooms = RoomManager(this, repository, photos)
    }
}
