package vn.vuta.callguard

import android.content.Context
import android.net.Uri
import android.provider.DocumentsContract
import androidx.work.Worker
import androidx.work.WorkerParameters
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class CloudBackupWorker(context: Context, params: WorkerParameters) : Worker(context, params) {
    override fun doWork(): Result {
        return try {
            val prefs = applicationContext.getSharedPreferences("vuta_cloud_backup", Context.MODE_PRIVATE)
            val tree = prefs.getString("folder_uri", null) ?: return Result.failure()
            val passphrase = BackupPassphraseVault.read(applicationContext) ?: return Result.failure()
            val root = SpamStore(applicationContext).exportJson()
                .put("backupCreatedAt", System.currentTimeMillis())
            val encrypted = BackupCrypto.encrypt(root.toString().toByteArray(Charsets.UTF_8), passphrase)

            val treeUri = Uri.parse(tree)
            val documentId = DocumentsContract.getTreeDocumentId(treeUri)
            val parent = DocumentsContract.buildDocumentUriUsingTree(treeUri, documentId)
            val fileName = "VutaCallGuard_${SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())}.vgb"
            val fileUri = DocumentsContract.createDocument(
                applicationContext.contentResolver,
                parent,
                "application/octet-stream",
                fileName
            ) ?: return Result.retry()

            val output = applicationContext.contentResolver.openOutputStream(fileUri, "w")
                ?: return Result.retry()
            output.use { it.write(encrypted) }

            prefs.edit()
                .putLong("last_success", System.currentTimeMillis())
                .putString("last_file", fileName)
                .putString("last_status", "OK")
                .apply()
            Result.success()
        } catch (error: Exception) {
            applicationContext.getSharedPreferences("vuta_cloud_backup", Context.MODE_PRIVATE)
                .edit()
                .putString("last_status", error.message ?: "ERROR")
                .apply()
            Result.retry()
        }
    }
}
