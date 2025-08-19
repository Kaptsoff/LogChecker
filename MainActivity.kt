package com.example.logchecker

import android.Manifest
import android.annotation.SuppressLint
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import java.io.BufferedReader
import java.io.BufferedWriter
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import android.text.Spannable
import android.text.SpannableString
import android.text.style.BackgroundColorSpan
import android.widget.SearchView
import androidx.core.content.ContextCompat
import android.view.View
import android.widget.LinearLayout

class MainActivity : AppCompatActivity() {

    private lateinit var editTextContent: EditText
    private var currentFileUri: Uri? = null
    private lateinit var searchView: SearchView
    private lateinit var prevButton: Button
    private lateinit var nextButton: Button
    private lateinit var openFileButton: Button
    private lateinit var saveButton: Button

    private var searchResults = mutableListOf<Int>()
    private var currentResultIndex = -1

    @SuppressLint("MissingInflatedId")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        editTextContent = findViewById(R.id.editTextContent)
        openFileButton = findViewById(R.id.openFileButton)
        saveButton = findViewById(R.id.saveButton)
        searchView = findViewById(R.id.searchView)
        prevButton = findViewById(R.id.prevButton)
        nextButton = findViewById(R.id.nextButton)

        setupSearchFunctionality()
        setupNavigationButtons()

        ActivityCompat.requestPermissions(
            this,
            arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE, Manifest.permission.WRITE_EXTERNAL_STORAGE),
            1
        )

        openFileButton.setOnClickListener {
            openFilePicker()
        }

        saveButton.setOnClickListener {
            saveFile()
        }
    }

    private fun setupSearchFunctionality() {
        searchView.setOnQueryTextListener(object : SearchView.OnQueryTextListener {
            override fun onQueryTextSubmit(query: String?): Boolean {
                query?.let { searchInText(it) }
                return false
            }

            override fun onQueryTextChange(newText: String?): Boolean {
                newText?.let { searchInText(it) }
                return false
            }
        })

        searchView.setOnCloseListener {
            clearSearch()
            true
        }
    }

    private fun clearSearch() {
        searchView.setQuery("", false)
        searchView.isIconified = true
        editTextContent.text = editTextContent.text // Обновляем текст, чтобы убрать выделение
        searchResults.clear()
        currentResultIndex = -1
    }

    private fun searchInText(query: String) {
        val text = editTextContent.text.toString()
        val spannable = SpannableString(text)

        val clearSpan = BackgroundColorSpan(ContextCompat.getColor(this, android.R.color.transparent))
        spannable.setSpan(clearSpan, 0, text.length, Spannable.SPAN_EXCLUSIVE_EXCLUSIVE)

        searchResults.clear()
        currentResultIndex = -1

        var indexOfKeyword = text.indexOf(query, 0, ignoreCase = true)
        while (indexOfKeyword >= 0) {
            searchResults.add(indexOfKeyword)
            spannable.setSpan(
                BackgroundColorSpan(ContextCompat.getColor(this, android.R.color.holo_blue_light)),
                indexOfKeyword,
                indexOfKeyword + query.length,
                Spannable.SPAN_EXCLUSIVE_EXCLUSIVE
            )
            indexOfKeyword = text.indexOf(query, indexOfKeyword + query.length, ignoreCase = true)
        }

        editTextContent.setText(spannable)

        if (searchResults.isNotEmpty()) {
            currentResultIndex = 0
            highlightCurrentResult()
        }
    }

    private fun setupNavigationButtons() {
        prevButton.setOnClickListener {
            if (searchResults.isNotEmpty() && currentResultIndex > 0) {
                currentResultIndex--
                highlightCurrentResult()
            }
        }

        nextButton.setOnClickListener {
            if (searchResults.isNotEmpty() && currentResultIndex < searchResults.size - 1) {
                currentResultIndex++
                highlightCurrentResult()
            }
        }
    }

    private fun highlightCurrentResult() {
        if (currentResultIndex >= 0 && currentResultIndex < searchResults.size) {
            val start = searchResults[currentResultIndex]
            val end = start + searchView.query.length

            editTextContent.setSelection(start, end)
            editTextContent.requestFocus()
        }
    }

    private fun openFilePicker() {
        val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
            type = "*/*"
            addCategory(Intent.CATEGORY_OPENABLE)
            putExtra(Intent.EXTRA_MIME_TYPES, arrayOf("text/plain", "text/csv", "application/octet-stream"))
        }
        filePickerLauncher.launch(intent)
    }

    private val filePickerLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode == RESULT_OK) {
            result.data?.data?.also { uri ->
                currentFileUri = uri
                readFile(uri)
            }
        }
    }

    private fun readFile(uri: Uri) {
        val content = readAsText(uri)

        content?.let {
            editTextContent.setText(it)
        } ?: run {
            Toast.makeText(this, "Error reading file", Toast.LENGTH_SHORT).show()
        }
    }

    private fun readAsText(uri: Uri): String? {
        return contentResolver.openInputStream(uri)?.use { inputStream ->
            BufferedReader(InputStreamReader(inputStream)).use { reader ->
                reader.readText()
            }
        }
    }

    private fun saveFile() {
        currentFileUri?.let { uri ->
            try {
                contentResolver.openOutputStream(uri)?.use { outputStream ->
                    val writer = BufferedWriter(OutputStreamWriter(outputStream))
                    writer.write(editTextContent.text.toString())
                    writer.flush()
                    Toast.makeText(this, "File saved successfully", Toast.LENGTH_SHORT).show()
                }
            } catch (e: Exception) {
                Toast.makeText(this, "Error saving file", Toast.LENGTH_SHORT).show()
            }
        } ?: run {
            Toast.makeText(this, "No file loaded", Toast.LENGTH_SHORT).show()
        }
    }
}
