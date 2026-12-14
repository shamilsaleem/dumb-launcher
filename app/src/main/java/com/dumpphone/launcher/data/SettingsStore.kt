package com.dumpphone.launcher.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.core.Serializer
import androidx.datastore.dataStore
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.InputStream
import java.io.OutputStream

private val launcherJson = Json {
    ignoreUnknownKeys = true
    prettyPrint = true
}

object LauncherSerializer : Serializer<LauncherState> {
    override val defaultValue: LauncherState = LauncherState()

    override suspend fun readFrom(input: InputStream): LauncherState {
        return try {
            val text = input.readBytes().decodeToString()
            if (text.isBlank()) {
                defaultValue
            } else {
                launcherJson.decodeFromString<LauncherState>(text).sanitized()
            }
        } catch (_: Exception) {
            defaultValue
        }
    }

    override suspend fun writeTo(t: LauncherState, output: OutputStream) {
        output.write(launcherJson.encodeToString(t).encodeToByteArray())
    }
}

val Context.launcherDataStore: DataStore<LauncherState> by dataStore(
    fileName = "launcher.json",
    serializer = LauncherSerializer
)
