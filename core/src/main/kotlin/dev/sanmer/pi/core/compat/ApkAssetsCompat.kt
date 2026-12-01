package dev.sanmer.pi.core.compat

import android.content.Context
import android.content.res.ApkAssets
import android.os.Build
import android.os.Handler
import android.os.HandlerThread
import android.os.ParcelFileDescriptor
import android.os.ProxyFileDescriptorCallback
import android.os.storage.StorageManager
import android.util.Log
import androidx.annotation.RequiresApi
import kotlinx.io.Source
import kotlinx.io.asSink
import java.io.File
import java.io.FileDescriptor

object ApkAssetsCompat {
    const val TAG = "ApkAssetsCompat"

    inline fun <R> createTemp(
        source: Source,
        cacheDir: File?,
        block: (ApkAssets) -> R
    ): R {
        val temp = File.createTempFile("stream", "", cacheDir)
        return try {
            temp.outputStream().use { output ->
                source.use { source ->
                    source.transferTo(output.asSink())
                }
            }
            val apkAssets = when {
                BuildCompat.atLeastR -> ApkAssets.loadFromPath(
                    temp.absolutePath,
                    0,
                    null
                )

                else -> ApkAssets.loadFromPath(
                    temp.absolutePath,
                    false,
                    false
                )
            }
            AutoCloseable { apkAssets.close() }.use { block(apkAssets) }
        } finally {
            if (temp.delete()) Log.d(TAG, "Deleted $temp")
        }
    }

    inline fun <R> openFd(
        fd: FileDescriptor,
        friendlyName: String = fd.toString(),
        block: (ApkAssets) -> R
    ): R {
        val apkAssets = when {
            BuildCompat.atLeastR -> ApkAssets.loadFromFd(
                fd,
                friendlyName,
                0,
                null
            )

            else -> ApkAssets.loadFromFd(
                fd,
                friendlyName,
                false,
                false
            )
        }
        return AutoCloseable { apkAssets.close() }.use { block(apkAssets) }
    }

    @RequiresApi(Build.VERSION_CODES.R)
    inline fun <R> openFd(
        fd: FileDescriptor,
        offset: Long,
        length: Long,
        friendlyName: String = fd.toString(),
        block: (ApkAssets) -> R
    ): R {
        val apkAssets = ApkAssets.loadFromFd(
            fd,
            friendlyName,
            offset,
            length,
            0,
            null
        )
        return AutoCloseable { apkAssets.close() }.use { block(apkAssets) }
    }

    class AutoQuitThreadCallback(
        private val callback: ProxyFileDescriptorCallback,
        private val thread: HandlerThread
    ) : ProxyFileDescriptorCallback() {
        override fun onGetSize() = callback.onGetSize()

        override fun onRead(offset: Long, size: Int, data: ByteArray) =
            callback.onRead(offset, size, data)

        override fun onRelease() {
            callback.onRelease()
            if (thread.quitSafely()) Log.d(TAG, "Stopped $thread")
        }
    }

    inline fun <R> openFd(
        context: Context,
        callback: ProxyFileDescriptorCallback,
        friendlyName: String = callback.toString(),
        block: (ApkAssets) -> R
    ): R {
        val storage = requireNotNull(context.getSystemService(StorageManager::class.java)) {
            "Expect StorageManager"
        }
        val thread = HandlerThread(friendlyName).apply { start() }
        return storage.openProxyFileDescriptor(
            ParcelFileDescriptor.MODE_READ_ONLY,
            AutoQuitThreadCallback(callback, thread),
            Handler(thread.looper)
        ).use { pfd ->
            openFd(pfd.fileDescriptor, friendlyName, block)
        }
    }
}