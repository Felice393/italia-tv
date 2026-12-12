package com.italiatv.app.lcn

import org.json.JSONArray
import org.json.JSONObject

data class LcnChannel(
    val id: String,
    val number: Int,
    val name: String,
    val categories: List<String>,
    val aliases: List<String>,
    val onlyWithStream: Boolean,
)

data class LcnCategory(val id: String, val name: String)

/** Numerazione LCN: indipendente dalla playlist e aggiornabile cambiando lcn.json. */
data class LcnData(
    val version: Int,
    val categories: List<LcnCategory>,
    val localNames: List<String>,
    val channels: List<LcnChannel>,
) {
    companion object {
        fun parse(json: String): LcnData {
            val root = JSONObject(json)
            fun JSONArray.strings() = (0 until length()).map { getString(it) }
            fun JSONArray.objects() = (0 until length()).map { getJSONObject(it) }
            return LcnData(
                version = root.getInt("version"),
                categories = root.getJSONArray("categories").objects()
                    .map { LcnCategory(it.getString("id"), it.getString("name")) },
                localNames = root.getJSONArray("localNames").strings(),
                channels = root.getJSONArray("channels").objects().map {
                    LcnChannel(
                        id = it.getString("id"),
                        number = it.getInt("number"),
                        name = it.getString("name"),
                        categories = it.getJSONArray("categories").strings(),
                        aliases = it.getJSONArray("aliases").strings(),
                        onlyWithStream = it.optBoolean("onlyWithStream"),
                    )
                },
            )
        }
    }
}
