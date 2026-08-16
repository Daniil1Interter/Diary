package com.example.diary.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

class NotesRepository(context: Context) {
    private val notesFile = File(context.filesDir, FILE_NAME)

    fun load(): List<DiaryNote> {
        if (!notesFile.exists()) return emptyList()

        return runCatching {
            val json = JSONArray(notesFile.readText())
            buildList {
                for (index in 0 until json.length()) {
                    val item = json.getJSONObject(index)
                    add(
                        DiaryNote(
                            createdAt = item.getLong(KEY_CREATED_AT),
                            text = item.getString(KEY_TEXT),
                        ),
                    )
                }
            }.sortedByDescending(DiaryNote::createdAt)
        }.getOrDefault(emptyList())
    }

    fun save(notes: List<DiaryNote>) {
        val json = JSONArray()
        notes.sortedByDescending(DiaryNote::createdAt).forEach { note ->
            json.put(
                JSONObject()
                    .put(KEY_CREATED_AT, note.createdAt)
                    .put(KEY_TEXT, note.text),
            )
        }

        val temporaryFile = File(notesFile.parentFile, "$FILE_NAME.tmp")
        temporaryFile.writeText(json.toString(2))
        if (!temporaryFile.renameTo(notesFile)) {
            notesFile.writeText(temporaryFile.readText())
            temporaryFile.delete()
        }
    }

    private companion object {
        const val FILE_NAME = "notes.json"
        const val KEY_CREATED_AT = "createdAt"
        const val KEY_TEXT = "text"
    }
}
