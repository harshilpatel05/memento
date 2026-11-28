package com.memento.platform.storage

import android.content.Context
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream

class AndroidFileOperations(
    private val context: Context,
) : FileOperations {

    override fun exists(path: String): Boolean = File(path).exists()

    override fun length(path: String): Long = File(path).length()

    override fun delete(path: String): Boolean = File(path).delete()

    override fun copyWithVerify(srcPath: String, destPath: String): Boolean {
        val srcFile = File(srcPath)
        if (!srcFile.exists()) return false
        val destFile = File(destPath)
        destFile.parentFile?.mkdirs()

        try {
            FileInputStream(srcFile).use { input ->
                FileOutputStream(destFile).use { output ->
                    input.copyTo(output)
                }
            }
            return destFile.exists() && destFile.length() == srcFile.length()
        } catch (e: Exception) {
            destFile.delete()
            return false
        }
    }

    override fun moveAtomicInAppDir(tmpPath: String, finalPath: String): Boolean {
        val tmpFile = File(tmpPath)
        val finalFile = File(finalPath)
        finalFile.parentFile?.mkdirs()
        return tmpFile.renameTo(finalFile)
    }

    override fun ensureDir(dirPath: String): Boolean {
        val dir = File(dirPath)
        return if (dir.exists()) dir.isDirectory else dir.mkdirs()
    }
}
