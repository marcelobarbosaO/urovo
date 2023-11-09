package br.com.hapvida.wvhotelaria.utils

import android.app.DownloadManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.widget.Toast
import androidx.core.content.FileProvider
import java.io.File
import java.net.URI
import android.provider.Settings as GlobalSettings

class UpdateManager(private val context: Context) {

    private var downloadId: Long = -1

    private val downloadReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent?.getLongExtra(DownloadManager.EXTRA_DOWNLOAD_ID, -1) == downloadId) {
                handleDownloadStatus()
            }
        }
    }

    fun getDownloadId(): Long {
        return downloadId
    }

    fun downloadAndInstallUpdate(downloadUrl: String) {
        context.registerReceiver(downloadReceiver, IntentFilter(DownloadManager.ACTION_DOWNLOAD_COMPLETE))
        val downloadManager = context.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager

        val request = DownloadManager.Request(Uri.parse(downloadUrl)).apply {
            showToast(Constants.BAIXANDO_A_NOVA_VERSAO)
            setTitle(Constants.ATUALIZACAO_DO_APP_HOTELARIA)
            setDescription(Constants.BAIXANDO_A_NOVA_VERSAO)
            setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
            setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, Constants.HAPP_HOTELARIA_APK)
        }

        downloadId = downloadManager.enqueue(request)
        handleDownloadStatus()
    }

    private fun handleDownloadStatus() {
        val downloadManager = context.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager

        val query = DownloadManager.Query().apply {
            setFilterById(downloadId)
        }

        val cursor = downloadManager.query(query)

        if (cursor.moveToFirst()) {
            val status = cursor.getInt(cursor.getColumnIndex(DownloadManager.COLUMN_STATUS))

            when (status) {
                DownloadManager.STATUS_SUCCESSFUL -> {
                    val downloadFileUri = cursor.getString(cursor.getColumnIndex(DownloadManager.COLUMN_LOCAL_URI))

                    if (downloadFileUri != null) {
                        val apkFile = File(URI(downloadFileUri))
                        if (apkFile.exists()) {
                            val apkUri = getUriForFile(apkFile)
                            installUpdate(apkUri)
                        } else {
                            showToast(Constants.ARQUIVO_APK_NAO_ENCONTRADO)
                        }
                    } else {
                        showToast(Constants.URI_INVALIDO_OU_INESPERADO)
                    }

                    cleanup()
                }
                DownloadManager.STATUS_FAILED -> {
                    showToast(Constants.FALHA_AO_BAIXAR_A_ATUALIZACAO)
                    cleanup()
                }
                DownloadManager.STATUS_PAUSED, DownloadManager.STATUS_PENDING, DownloadManager.STATUS_RUNNING -> {
                    // Atualizar notificação de progresso
                }
            }
        }
        cursor.close()
    }

    private fun installUpdate(apkUri: Uri) {
        val intent = Intent(Intent.ACTION_VIEW)
        intent.setDataAndType(apkUri, "application/vnd.android.package-archive")
        intent.flags = Intent.FLAG_GRANT_READ_URI_PERMISSION

        try {
            context.startActivity(intent)
            downloadId = -1
        } catch (e: Exception) {
            downloadId = -1
            showToast(Constants.ERRO_AO_INSTALAR_A_ATUALIZACAO)
            handleInstallationError(e)
        }
    }

    private fun getUriForFile(file: File): Uri {
        return FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    }

    private fun cleanup() {
        downloadId = -1
        context.unregisterReceiver(downloadReceiver)
    }

    private fun handleInstallationError(exception: Exception) {
        // Tratar erros de instalação, como falta de permissões
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            if (!context.packageManager.canRequestPackageInstalls()) {
                // Habilitar o App Hotelaria 2.0 e Meus Arquivos.
                val intent = Intent(GlobalSettings.ACTION_MANAGE_UNKNOWN_APP_SOURCES)
                intent.data = Uri.parse("package:${context.packageName}")
                context.startActivity(intent)
            }
        }
    }

    fun deleteApkFilesInDownloadFolder() {
        val downloadFolder = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
        val files = downloadFolder.listFiles { file -> file.isFile && file.name.endsWith(".apk") }

        files?.forEach { file ->
            if (file.delete()) {
                showToast(Constants.ARQUIVOS_APKS_EXCLUIDOS_SUCESSO_PASTA_DOWNLOADS)
            } else {
                // Tratar erro ao excluir o arquivo, se necessário
                showToast(Constants.ERRO_AO_EXCLUIR_O_ARQUIVO_TENTE_NOVAMENTE)
            }
        }
    }

    private fun showToast(message: String) {
        Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
    }
}
