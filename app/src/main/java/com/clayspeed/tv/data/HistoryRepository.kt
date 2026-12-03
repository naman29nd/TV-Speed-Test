package com.clayspeed.tv.data

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import com.clayspeed.tv.domain.SpeedSample
import com.clayspeed.tv.domain.SpeedTestResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

class HistoryRepository(context: Context) {

    private val dbHelper = HistoryDbHelper(context.applicationContext)
    private val _results = MutableStateFlow<List<SpeedTestResult>>(emptyList())
    val results: StateFlow<List<SpeedTestResult>> = _results.asStateFlow()

    suspend fun loadHistory(limit: Int = 100) {
        val loaded = withContext(Dispatchers.IO) {
            queryResults(limit)
        }
        _results.value = loaded
    }

    suspend fun saveResult(result: SpeedTestResult): SpeedTestResult {
        val insertedId = withContext(Dispatchers.IO) {
            val db = dbHelper.writableDatabase
            val cv = ContentValues().apply {
                put(COL_TIMESTAMP, result.timestampMs)
                put(COL_DOWNLOAD, result.downloadMbps)
                put(COL_UPLOAD, result.uploadMbps)
                put(COL_PING, result.pingMs)
                put(COL_JITTER, result.jitterMs)
                if (result.loadedLatencyMs != null) put(COL_LOADED_LATENCY, result.loadedLatencyMs) else putNull(COL_LOADED_LATENCY)
                if (result.packetRetransmissionPercent != null) put(COL_RETRANS, result.packetRetransmissionPercent) else putNull(COL_RETRANS)
                if (result.stabilityPercent != null) put(COL_STABILITY, result.stabilityPercent) else putNull(COL_STABILITY)
                put(COL_CONN_TYPE, result.connectionType)
                put(COL_SERVER_LOC, result.serverLocation)
                put(COL_SERVER_MACHINE, result.serverMachine)
                put(COL_PROVIDER, result.providerName)
                put(COL_DATA_SAVER, if (result.dataSaverMode) 1 else 0)
                put(COL_DL_SERIES, encodeSamples(result.downloadSamples))
                put(COL_UL_SERIES, encodeSamples(result.uploadSamples))
            }
            val id = db.insert(TABLE_HISTORY, null, cv)
            // Keep storage compact by trimming older rows beyond 250 entries
            db.execSQL(
                "DELETE FROM $TABLE_HISTORY WHERE $COL_ID NOT IN " +
                    "(SELECT $COL_ID FROM $TABLE_HISTORY ORDER BY $COL_TIMESTAMP DESC LIMIT 250)"
            )
            id
        }
        val saved = result.copy(id = insertedId)
        _results.value = listOf(saved) + _results.value.take(99)
        return saved
    }

    suspend fun deleteResult(id: Long) {
        withContext(Dispatchers.IO) {
            dbHelper.writableDatabase.delete(TABLE_HISTORY, "$COL_ID = ?", arrayOf(id.toString()))
        }
        _results.value = _results.value.filterNot { it.id == id }
    }

    suspend fun clearAll() {
        withContext(Dispatchers.IO) {
            dbHelper.writableDatabase.delete(TABLE_HISTORY, null, null)
        }
        _results.value = emptyList()
    }

    private fun queryResults(limit: Int): List<SpeedTestResult> {
        val list = mutableListOf<SpeedTestResult>()
        val db = dbHelper.readableDatabase
        db.query(
            TABLE_HISTORY,
            null,
            null,
            null,
            null,
            null,
            "$COL_TIMESTAMP DESC",
            limit.toString()
        ).use { cursor ->
            val idxId = cursor.getColumnIndexOrThrow(COL_ID)
            val idxTs = cursor.getColumnIndexOrThrow(COL_TIMESTAMP)
            val idxDl = cursor.getColumnIndexOrThrow(COL_DOWNLOAD)
            val idxUl = cursor.getColumnIndexOrThrow(COL_UPLOAD)
            val idxPing = cursor.getColumnIndexOrThrow(COL_PING)
            val idxJitter = cursor.getColumnIndexOrThrow(COL_JITTER)
            val idxLoaded = cursor.getColumnIndexOrThrow(COL_LOADED_LATENCY)
            val idxRetrans = cursor.getColumnIndexOrThrow(COL_RETRANS)
            val idxStab = cursor.getColumnIndexOrThrow(COL_STABILITY)
            val idxConn = cursor.getColumnIndexOrThrow(COL_CONN_TYPE)
            val idxLoc = cursor.getColumnIndexOrThrow(COL_SERVER_LOC)
            val idxMachine = cursor.getColumnIndexOrThrow(COL_SERVER_MACHINE)
            val idxProvider = cursor.getColumnIndexOrThrow(COL_PROVIDER)
            val idxSaver = cursor.getColumnIndexOrThrow(COL_DATA_SAVER)
            val idxDlSeries = cursor.getColumnIndexOrThrow(COL_DL_SERIES)
            val idxUlSeries = cursor.getColumnIndexOrThrow(COL_UL_SERIES)

            while (cursor.moveToNext()) {
                list.add(
                    SpeedTestResult(
                        id = cursor.getLong(idxId),
                        timestampMs = cursor.getLong(idxTs),
                        downloadMbps = cursor.getDouble(idxDl),
                        uploadMbps = cursor.getDouble(idxUl),
                        pingMs = cursor.getDouble(idxPing),
                        jitterMs = cursor.getDouble(idxJitter),
                        loadedLatencyMs = if (cursor.isNull(idxLoaded)) null else cursor.getDouble(idxLoaded),
                        packetRetransmissionPercent = if (cursor.isNull(idxRetrans)) null else cursor.getDouble(idxRetrans),
                        stabilityPercent = if (cursor.isNull(idxStab)) null else cursor.getDouble(idxStab),
                        connectionType = cursor.getString(idxConn) ?: "Unknown",
                        serverLocation = cursor.getString(idxLoc) ?: "Unknown",
                        serverMachine = cursor.getString(idxMachine) ?: "",
                        providerName = cursor.getString(idxProvider) ?: "M-Lab NDT7",
                        dataSaverMode = cursor.getInt(idxSaver) == 1,
                        downloadSamples = decodeSamples(cursor.getString(idxDlSeries)),
                        uploadSamples = decodeSamples(cursor.getString(idxUlSeries))
                    )
                )
            }
        }
        return list
    }

    private fun encodeSamples(samples: List<SpeedSample>): String {
        // Downsample stored series to at most 40 points to keep DB tiny
        val step = (samples.size / 40).coerceAtLeast(1)
        val arr = JSONArray()
        for (i in samples.indices step step) {
            val s = samples[i]
            arr.put(JSONObject().apply {
                put("t", s.elapsedMs)
                put("v", s.mbps)
            })
        }
        return arr.toString()
    }

    private fun decodeSamples(raw: String?): List<SpeedSample> {
        if (raw.isNullOrBlank()) return emptyList()
        return try {
            val arr = JSONArray(raw)
            val list = ArrayList<SpeedSample>(arr.length())
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                list.add(SpeedSample(obj.optLong("t"), obj.optDouble("v")))
            }
            list
        } catch (_: Exception) {
            emptyList()
        }
    }

    private class HistoryDbHelper(context: Context) : SQLiteOpenHelper(context, DB_NAME, null, DB_VERSION) {
        override fun onCreate(db: SQLiteDatabase) {
            db.execSQL(
                """
                CREATE TABLE $TABLE_HISTORY (
                    $COL_ID INTEGER PRIMARY KEY AUTOINCREMENT,
                    $COL_TIMESTAMP INTEGER NOT NULL,
                    $COL_DOWNLOAD REAL NOT NULL,
                    $COL_UPLOAD REAL NOT NULL,
                    $COL_PING REAL NOT NULL,
                    $COL_JITTER REAL NOT NULL,
                    $COL_LOADED_LATENCY REAL,
                    $COL_RETRANS REAL,
                    $COL_STABILITY REAL,
                    $COL_CONN_TYPE TEXT NOT NULL,
                    $COL_SERVER_LOC TEXT NOT NULL,
                    $COL_SERVER_MACHINE TEXT NOT NULL,
                    $COL_PROVIDER TEXT NOT NULL,
                    $COL_DATA_SAVER INTEGER NOT NULL DEFAULT 0,
                    $COL_DL_SERIES TEXT,
                    $COL_UL_SERIES TEXT
                )
                """.trimIndent()
            )
            db.execSQL("CREATE INDEX idx_history_ts ON $TABLE_HISTORY($COL_TIMESTAMP DESC)")
        }

        override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
    }

    companion object {
        private const val DB_NAME = "clay_speed_history.db"
        private const val DB_VERSION = 1
        private const val TABLE_HISTORY = "speed_history"
        private const val COL_ID = "id"
        private const val COL_TIMESTAMP = "timestamp_ms"
        private const val COL_DOWNLOAD = "download_mbps"
        private const val COL_UPLOAD = "upload_mbps"
        private const val COL_PING = "ping_ms"
        private const val COL_JITTER = "jitter_ms"
        private const val COL_LOADED_LATENCY = "loaded_latency_ms"
        private const val COL_RETRANS = "retrans_percent"
        private const val COL_STABILITY = "stability_percent"
        private const val COL_CONN_TYPE = "connection_type"
        private const val COL_SERVER_LOC = "server_location"
        private const val COL_SERVER_MACHINE = "server_machine"
        private const val COL_PROVIDER = "provider_name"
        private const val COL_DATA_SAVER = "data_saver"
        private const val COL_DL_SERIES = "dl_series"
        private const val COL_UL_SERIES = "ul_series"
    }
}
