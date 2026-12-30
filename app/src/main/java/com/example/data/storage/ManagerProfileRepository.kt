package com.example.data.storage

import android.content.Context
import com.example.data.model.CoachingLicence
import com.example.data.model.ManagerProfile
import com.example.data.model.ManagerStyle
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

/**
 * Persists previously created ManagerProfile entries separately from career save slots
 * so existing saves are never affected.
 */
class ManagerProfileRepository(private val context: Context) {

    private val file: File
        get() = File(context.filesDir, FILE_NAME)

    fun listProfiles(): List<ManagerProfile> {
        if (!file.exists() || file.length() == 0L) return emptyList()
        return runCatching {
            val arr = JSONArray(file.readText(Charsets.UTF_8))
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val licence = CoachingLicence.entries.firstOrNull { it.name == o.optString("lic") }
                        ?: CoachingLicence.NATIONAL_C
                    val style = ManagerStyle.entries.firstOrNull { it.name == o.optString("sty") }
                        ?: ManagerStyle.BALANCED
                    add(
                        ManagerProfile(
                            id = o.optString("id", "mgr_$i"),
                            name = o.optString("nm", "مدرب"),
                            nationality = o.optString("nat", "مصر"),
                            age = o.optInt("age", 36).coerceIn(24, 80),
                            avatarIndex = o.optInt("av", 0).coerceIn(0, 7),
                            licence = licence,
                            style = style,
                            createdAt = o.optLong("ts", 0L),
                        )
                    )
                }
            }.sortedByDescending { it.createdAt }
        }.getOrDefault(emptyList())
    }

    fun saveProfile(profile: ManagerProfile) {
        val current = listProfiles().filterNot { it.id == profile.id }
        writeAll(listOf(profile) + current)
    }

    fun deleteProfile(profileId: String) {
        writeAll(listProfiles().filterNot { it.id == profileId })
    }

    private fun writeAll(list: List<ManagerProfile>) {
        val arr = JSONArray()
        list.forEach { p ->
            arr.put(JSONObject().apply {
                put("id", p.id)
                put("nm", p.name)
                put("nat", p.nationality)
                put("age", p.age)
                put("av", p.avatarIndex)
                put("lic", p.licence.name)
                put("sty", p.style.name)
                put("ts", p.createdAt)
            })
        }
        val tmp = File(context.filesDir, "$FILE_NAME.tmp")
        runCatching {
            tmp.writeText(arr.toString(), Charsets.UTF_8)
            if (!tmp.renameTo(file)) {
                file.writeText(arr.toString(), Charsets.UTF_8)
                tmp.delete()
            }
        }
    }

    companion object {
        private const val FILE_NAME = "manager_profiles.json"
    }
}
