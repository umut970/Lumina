package com.example.parser

import android.content.Context
import android.net.Uri
import com.example.data.db.AppDatabase
import com.example.data.model.ParsedClassEntity
import com.example.data.model.ParsedMethodEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.BufferedReader
import java.io.InputStreamReader

class DumpParser(private val context: Context, private val database: AppDatabase) {

    // Regex patterns for parsing. Very simplified.
    private val namespaceRegex = Regex("^// Namespace: (.*)")
    private val classRegex = Regex("^public class (.*) // TypeDefIndex: (\\d+)")
    private val methodRegex = Regex("^\\s+// RVA: (0x[0-9A-Fa-f]+) Offset: (0x[0-9A-Fa-f]+).*")
    private val methodDeclRegex = Regex("^\\s+(public|private|internal|protected)\\s+(.*)\\s+(.*)\\((.*)\\)\\s*\\{.*\\}")

    suspend fun parseDumpFile(projectId: Long, uri: Uri, onProgress: (String) -> Unit) {
        withContext(Dispatchers.IO) {
            val contentResolver = context.contentResolver
            val inputStream = contentResolver.openInputStream(uri)
                ?: throw IllegalArgumentException("Cannot open file")

            var currentNamespace = ""
            var currentClassId: Long = -1L
            var currentClassEntity: ParsedClassEntity? = null
            
            val classesToInsert = mutableListOf<ParsedClassEntity>()
            val methodsToInsert = mutableListOf<ParsedMethodEntity>()
            var lineCount = 0

            BufferedReader(InputStreamReader(inputStream)).use { reader ->
                var line: String? = reader.readLine()
                var currentOffset = ""

                while (line != null) {
                    lineCount++
                    if (lineCount % 10000 == 0) {
                        withContext(Dispatchers.Main) {
                            onProgress("Parsing line $lineCount...")
                        }
                    }

                    when {
                        namespaceRegex.matches(line) -> {
                            currentNamespace = namespaceRegex.find(line)?.groupValues?.get(1) ?: ""
                        }
                        classRegex.matches(line) -> {
                            val className = classRegex.find(line)?.groupValues?.get(1) ?: "Unknown"
                            currentClassEntity = ParsedClassEntity(
                                projectId = projectId,
                                name = className,
                                namespace = currentNamespace,
                                modifiers = "public class",
                                parentClass = null,
                                offset = null
                            )
                            // In a real app we'd batch insert and get IDs. For simplicity:
                            val id = database.parserDao().insertClasses(listOf(currentClassEntity!!)).first()
                            currentClassId = id
                        }
                        methodRegex.matches(line) -> {
                            currentOffset = methodRegex.find(line)?.groupValues?.get(2) ?: ""
                        }
                        methodDeclRegex.matches(line) -> {
                            if (currentClassId != -1L && currentOffset.isNotEmpty()) {
                                val match = methodDeclRegex.find(line)
                                if (match != null) {
                                    val modifiers = match.groupValues[1]
                                    val returnType = match.groupValues[2]
                                    val name = match.groupValues[3]
                                    val parameters = match.groupValues[4]

                                    methodsToInsert.add(
                                        ParsedMethodEntity(
                                            classId = currentClassId,
                                            name = name,
                                            returnType = returnType,
                                            modifiers = modifiers,
                                            offset = currentOffset,
                                            parameters = parameters
                                        )
                                    )
                                    currentOffset = ""
                                }
                            }
                        }
                    }

                    // Batch inserts to prevent OOM and speed up DB
                    if (methodsToInsert.size >= 500) {
                        database.parserDao().insertMethods(methodsToInsert)
                        methodsToInsert.clear()
                    }

                    line = reader.readLine()
                }

                // Final flush
                if (methodsToInsert.isNotEmpty()) {
                    database.parserDao().insertMethods(methodsToInsert)
                }
            }

            withContext(Dispatchers.Main) {
                onProgress("Parsing complete! Processed $lineCount lines.")
            }
        }
    }
}
