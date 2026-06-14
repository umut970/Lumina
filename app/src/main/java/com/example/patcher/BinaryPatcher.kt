package com.example.patcher

import android.content.Context
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.RandomAccessFile

class BinaryPatcher(private val context: Context) {

    // Converts our simple String hex representation to ByteArray
    private fun hexStringToByteArray(s: String): ByteArray {
        val len = s.length
        val data = ByteArray(len / 2)
        var i = 0
        while (i < len) {
            data[i / 2] = ((Character.digit(s[i], 16) shl 4)
                    + Character.digit(s[i + 1], 16)).toByte()
            i += 2
        }
        return data
    }

    suspend fun patchBinary(uri: Uri, offsetHex: String, hexPayload: String): Result<Boolean> {
        return withContext(Dispatchers.IO) {
            try {
                // In a real scenario, we copy the SAF Uri to a local cache file, patch the local file, 
                // and then write it back. SAF doesn't support RandomAccessFile directly.
                val contentResolver = context.contentResolver
                
                val tempFile = File(context.cacheDir, "libil2cpp_temp.so")
                
                // Copy to temp
                contentResolver.openInputStream(uri)?.use { input ->
                    tempFile.outputStream().use { output ->
                        input.copyTo(output)
                    }
                }

                // Patch
                val raf = RandomAccessFile(tempFile, "rw")
                val offset = java.lang.Long.decode(offsetHex)
                raf.seek(offset)
                val bytes = hexStringToByteArray(hexPayload.replace(" ", ""))
                raf.write(bytes)
                raf.close()
                
                // Backup original
                // We'd add logic here to backup the original .so
                
                // Write back (Using DocumentFile or resolving URI to OutputStream)
                contentResolver.openOutputStream(uri, "wt")?.use { output ->
                    FileInputStream(tempFile).use { input ->
                        input.copyTo(output)
                    }
                }
                
                tempFile.delete()

                Result.success(true)
            } catch (e: Exception) {
                Result.failure(e)
            }
        }
    }
}
