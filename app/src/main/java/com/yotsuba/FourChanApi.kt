package com.yotsuba

import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class Board(val id: String, val title: String, val description: String)
data class ThreadItem(val board: String, val id: Int, val title: String, val preview: String, val replies: Int, val imageCount: Int, val thumbnailUrl: String?)
data class ChanPost(val id: Int, val name: String, val subject: String, val comment: String, val thumbnailUrl: String?, val imageUrl: String?)

object FourChanApi {
    private const val BASE = "https://a.4cdn.org"
    private suspend fun getJson(path: String): String = withContext(Dispatchers.IO) {
        val connection = URL(BASE + path).openConnection() as HttpURLConnection
        try {
            connection.requestMethod = "GET"
            connection.connectTimeout = 15000
            connection.readTimeout = 20000
            connection.setRequestProperty("User-Agent", "Yotsuba-Android/0.2 (4chan API client)")
            connection.setRequestProperty("Accept", "application/json")
            val code = connection.responseCode
            val stream = if (code in 200..299) connection.inputStream else connection.errorStream
            val body = stream.bufferedReader().use { it.readText() }
            if (code !in 200..299) error("4chan returned HTTP " + code)
            body
        } finally { connection.disconnect() }
    }

    suspend fun boards(): List<Board> {
        val array = JSONObject(getJson("/boards.json")).getJSONArray("boards")
        return buildList {
            for (i in 0 until array.length()) {
                val item = array.getJSONObject(i)
                if (item.optInt("ws_board", 0) == 1) add(Board(
                    item.optString("board"),
                    item.optString("title", item.optString("board")),
                    item.optString("meta_description")
                ))
            }
        }.sortedBy { it.id }
    }

    suspend fun catalog(board: String): List<ThreadItem> {
        val pages = JSONArray(getJson("/" + board + "/catalog.json"))
        val result = mutableListOf<ThreadItem>()
        for (p in 0 until pages.length()) {
            val page = pages.getJSONArray(p)
            for (i in 0 until page.length()) {
                val t = page.getJSONObject(i)
                val no = t.optInt("no")
                val tim = t.optLong("tim")
                val thumb = if (tim > 0) "https://i.4cdn.org/" + board + "/" + tim + "s.jpg" else null
                val subject = clean(t.optString("sub"))
                val comment = clean(t.optString("com"))
                result += ThreadItem(board, no, subject.ifBlank { comment.take(90).ifBlank { "Thread " + no } },
                    comment, t.optInt("replies"), t.optInt("images"), thumb)
            }
        }
        return result
    }

    suspend fun thread(board: String, id: Int): List<ChanPost> {
        val posts = JSONObject(getJson("/" + board + "/thread/" + id + ".json")).getJSONArray("posts")
        return buildList {
            for (i in 0 until posts.length()) {
                val p = posts.getJSONObject(i)
                val tim = p.optLong("tim")
                val ext = p.optString("ext")
                val thumb = if (tim > 0) "https://i.4cdn.org/" + board + "/" + tim + "s.jpg" else null
                val full = if (tim > 0 && ext.isNotBlank()) "https://i.4cdn.org/" + board + "/" + tim + ext else null
                add(ChanPost(p.optInt("no"), clean(p.optString("name")).ifBlank { "Anonymous" },
                    clean(p.optString("sub")), clean(p.optString("com")), thumb, full))
            }
        }
    }

    private fun clean(html: String): String = html
        .replace(Regex("(?i)<br\\s*/?>"), "\n")
        .replace(Regex("<[^>]*>"), "")
        .replace("&gt;", ">").replace("&lt;", "<").replace("&quot;", "\"")
        .replace("&#039;", "'").replace("&amp;", "&").trim()
}
