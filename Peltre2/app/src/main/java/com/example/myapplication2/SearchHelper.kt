package com.example.myapplication2

import android.text.Editable
import android.text.TextWatcher
import android.view.View
import android.widget.EditText
import android.widget.ImageButton
import java.text.Normalizer

/**
 * Normalizes text for accent- and case-insensitive search matching.
 */
fun String.normalizeForSearch(): String {
    val decomposed = Normalizer.normalize(this.trim().lowercase(), Normalizer.Form.NFD)
    return decomposed.replace(Regex("\\p{InCombiningDiacriticalMarks}+"), "")
}

/**
 * Binds a reusable search bar include (view_search_bar.xml) with hint, clear button,
 * and live query callback.
 */
fun View.bindSearchBar(hint: String, onQueryChanged: (String) -> Unit) {
    val editText = findViewById<EditText>(R.id.searchEditText)
    val clearBtn = findViewById<ImageButton>(R.id.clearSearchButton)
    editText.hint = hint

    editText.addTextChangedListener(object : TextWatcher {
        override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
        override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
            val query = s?.toString().orEmpty()
            clearBtn.visibility = if (query.isEmpty()) View.GONE else View.VISIBLE
            onQueryChanged(query)
        }
        override fun afterTextChanged(s: Editable?) = Unit
    })

    clearBtn.setOnClickListener {
        editText.text.clear()
    }
}

/**
 * Filters grouped header+item history lists while preserving matching date headers.
 */
fun <T> filterGroupedHistory(
    items: List<T>,
    rawQuery: String,
    isHeader: (T) -> Boolean,
    headerText: (T) -> String,
    itemMatches: (T, String) -> Boolean
): List<T> {
    val query = rawQuery.normalizeForSearch()
    if (query.isEmpty()) return items

    val result = mutableListOf<T>()
    var currentHeader: T? = null
    var headerMatched = false
    val matchingItemsForHeader = mutableListOf<T>()

    fun flushGroup() {
        val header = currentHeader ?: return
        if (headerMatched || matchingItemsForHeader.isNotEmpty()) {
            result.add(header)
            result.addAll(matchingItemsForHeader)
        }
        matchingItemsForHeader.clear()
    }

    for (entry in items) {
        if (isHeader(entry)) {
            flushGroup()
            currentHeader = entry
            headerMatched = headerText(entry).normalizeForSearch().contains(query)
        } else if (headerMatched || itemMatches(entry, query)) {
            matchingItemsForHeader.add(entry)
        }
    }
    flushGroup()
    return result
}
