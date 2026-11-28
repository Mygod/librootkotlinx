package be.mygod.librootkotlinx.impl

import android.os.Handler
import android.os.Looper
import android.os.ParcelFileDescriptor
import android.system.Os
import be.mygod.librootkotlinx.io.fdPath
import be.mygod.librootkotlinx.io.openReadChannel
import java.io.Closeable

internal class RootProcessStartupMarker : Closeable {
    private var markerRead: ParcelFileDescriptor?
    private var markerWrite: ParcelFileDescriptor?

    val markerPath get() = fdPath(checkNotNull(markerWrite))

    /**
     * The marker pipe's inode, which procfs shows as the `pipe:[<inode>]` target of the root shell's descriptor once it
     * has opened [markerPath]: both pipe ends share one pipefs dentry and inode, fstat reports that inode, and a procfs
     * fd link resolves through the file's path, which pipefs names after the inode.
     * https://android.googlesource.com/kernel/common/+/ef7460eabd6dc0cf87ee5ead6fd0d0b6c8c288f2/fs/pipe.c#782
     * https://android.googlesource.com/kernel/common/+/ef7460eabd6dc0cf87ee5ead6fd0d0b6c8c288f2/fs/pipe.c#721
     * https://android.googlesource.com/kernel/common/+/ef7460eabd6dc0cf87ee5ead6fd0d0b6c8c288f2/fs/stat.c#36
     * https://android.googlesource.com/kernel/common/+/ef7460eabd6dc0cf87ee5ead6fd0d0b6c8c288f2/fs/proc/fd.c#139
     * https://android.googlesource.com/kernel/common/+/ef7460eabd6dc0cf87ee5ead6fd0d0b6c8c288f2/fs/proc/base.c#1644
     */
    val markerInode get() = Os.fstat(checkNotNull(markerWrite).fileDescriptor).st_ino

    init {
        val marker = ParcelFileDescriptor.createPipe()
        markerRead = marker[0]
        markerWrite = marker[1]
    }

    fun openMarkerReadChannel() =
        checkNotNull(markerRead).openReadChannel(Handler(Looper.getMainLooper())).also { markerRead = null }

    fun closeMarkerWrite() {
        markerWrite?.close()
        markerWrite = null
    }

    override fun close() {
        markerRead?.close()
        markerRead = null
        closeMarkerWrite()
    }
}
