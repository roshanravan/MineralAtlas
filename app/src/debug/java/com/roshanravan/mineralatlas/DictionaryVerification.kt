package com.roshanravan.mineralatlas

import android.app.Activity
import android.app.Instrumentation
import android.os.Bundle
import kotlinx.coroutines.runBlocking
import org.json.JSONArray
import org.json.JSONObject

/** Local verification invokes the same store and packaged resources that back the UI. */
class DictionaryVerification : Instrumentation() {
    override fun onCreate(arguments: Bundle?) {
        super.onCreate(arguments)
        start()
    }

    override fun onStart() {
        val status = Bundle()
        try {
            val context = targetContext
            val repository = ScienceRepository(context)
            val input = context.filesDir.resolve("dictionary-verification-input.jsonl")
            val output = context.filesDir.resolve("dictionary-verification-output.jsonl")
            runBlocking {
                output.bufferedWriter().use { writer ->
                    input.bufferedReader().useLines { lines ->
                        lines.forEach { line ->
                            val request = JSONObject(line)
                            val text = request.getString("query")
                            val query = DictionaryQuery(
                                text, request.optString("category").takeIf(String::isNotEmpty)?.let(DictionaryCategory::valueOf),
                                request.optString("letter").singleOrNull(),
                                request.optString("status").takeIf(String::isNotEmpty)?.let(DictionaryStatus::valueOf)
                            )
                            val page = repository.dictionary.page(query, request.optInt("offset"), size = 20)
                            val result = JSONObject().put("hits", JSONArray(page.rows.map { hit ->
                                JSONObject().put("id", hit.id).put("match", hit.match)
                            })).put("total", page.total)
                            writer.appendLine(result.toString())
                        }
                    }
                }
            }
            status.putString("stream", "Dictionary verification finished\n")
            finish(Activity.RESULT_OK, status)
        } catch (error: Exception) {
            status.putString("stream", error.stackTraceToString())
            finish(Activity.RESULT_CANCELED, status)
        }
    }
}
