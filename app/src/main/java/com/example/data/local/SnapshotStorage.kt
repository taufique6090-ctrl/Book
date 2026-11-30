package com.example.data.local

import android.content.Context
import com.example.domain.model.BusinessSnapshot
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import java.io.File

data class PersistedBusinessData(
    val invoiceCounter: Int,
    val snapshot: BusinessSnapshot
)

class SnapshotStorage(context: Context) {

    private val file = File(context.filesDir, "business_snapshot_v1.json")

    private val moshi: Moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private val adapter = moshi.adapter(PersistedBusinessData::class.java)

    @Synchronized
    fun load(): PersistedBusinessData? {
        if (!file.exists()) return null
        return runCatching {
            adapter.fromJson(file.readText())
        }.getOrNull()
    }

    @Synchronized
    fun save(data: PersistedBusinessData) {
        runCatching {
            val tmpFile = File(file.parentFile, "${file.name}.tmp")
            tmpFile.writeText(adapter.toJson(data))
            if (!tmpFile.renameTo(file)) {
                file.writeText(adapter.toJson(data))
                tmpFile.delete()
            }
        }
    }
}
