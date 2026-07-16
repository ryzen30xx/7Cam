package com.sevencam.app

import fi.iki.elonen.NanoHTTPD
import java.io.InputStream
import kotlin.math.min

class MjpegServer(port: Int, private val onLog: (String) -> Unit) : NanoHTTPD("0.0.0.0", port) {

    private var currentJpeg: ByteArray? = null
    private val boundary = "7cam_mjpeg_boundary"

    private var currentFps = 0
    private var currentLoss = 0
    private var framesGenInSec = 0
    var framesSentInSec = 0
    private var lastSecond = System.currentTimeMillis() / 1000

    private var scale = 1.0f
    private var currentWidth = 0
    private var currentHeight = 0
    private var currentTemp = 0f

    fun getScale(): Float = scale

    fun setTemperature(temp: Float) {
        currentTemp = temp
    }

    fun updateFrame(jpeg: ByteArray, width: Int, height: Int) {
        currentJpeg = jpeg
        currentWidth = width
        currentHeight = height
        val thisSecond = System.currentTimeMillis() / 1000
        if (thisSecond != lastSecond) {
            currentFps = framesSentInSec
            val loss = if (framesGenInSec > 0) ((framesGenInSec - framesSentInSec).toFloat() / framesGenInSec * 100).toInt() else 0
            currentLoss = if (loss < 0) 0 else loss
            
            if (currentLoss > 15) {
                scale = kotlin.math.max(0.2f, scale - 0.2f)
            } else if (currentLoss < 5) {
                scale = kotlin.math.min(1.0f, scale + 0.1f)
            }

            framesGenInSec = 0
            framesSentInSec = 0
            lastSecond = thisSecond
        }
        framesGenInSec++
    }

    override fun serve(session: IHTTPSession): Response {
        if (session.uri == "/stream") {
            onLog("[${session.remoteIpAddress}] Client connected to /stream")
            val response = newChunkedResponse(Response.Status.OK, "multipart/x-mixed-replace; boundary=$boundary", MjpegInputStream(session.remoteIpAddress))
            response.addHeader("Cache-Control", "no-store, no-cache, must-revalidate, pre-check=0, post-check=0, max-age=0")
            response.addHeader("Pragma", "no-cache")
            response.addHeader("Connection", "close")
            return response
        }
        if (session.uri == "/stats") {
            val time = java.text.SimpleDateFormat("HH:mm:ss", java.util.Locale.getDefault()).format(java.util.Date())
            val json = """{"fps": $currentFps, "loss": $currentLoss, "width": $currentWidth, "height": $currentHeight, "temp": $currentTemp, "time": "$time"}"""
            val response = newFixedLengthResponse(Response.Status.OK, "application/json", json)
            response.addHeader("Access-Control-Allow-Origin", "*")
            return response
        }
        onLog("[${session.remoteIpAddress}] Client requested /")
        val html = """
            <html>
            <head>
                <title>7Cam Stream</title>
                <style>
                    body { margin:0; background:#000; display:flex; justify-content:center; align-items:center; height:100vh; overflow:hidden; font-family:monospace; }
                    img { width:100vw; height:100vh; object-fit:contain; }
                    #stats { position:absolute; top:10px; left:10px; background:rgba(0,0,0,0.6); color:#0f0; padding:10px; border-radius:5px; font-size:14px; z-index:10; }
                </style>
            </head>
            <body>
                <div id="stats">
                    Time: --:--:--<br>
                    Resolution: --x--<br>
                    FPS: 0<br>
                    Packet Loss: 0%<br>
                    Temp: 0°C
                </div>
                <img src="/stream" />
                <script>
                    setInterval(() => {
                        fetch('/stats').then(r => r.json()).then(data => {
                            document.getElementById('stats').innerHTML = 
                                'Time: ' + data.time + '<br>' +
                                'Resolution: ' + data.width + 'x' + data.height + '<br>' +
                                'FPS: ' + data.fps + '<br>' +
                                'Packet Loss: ' + data.loss + '%<br>' +
                                'Temp: ' + data.temp + '&deg;C';
                        }).catch(e => {});
                    }, 1000);
                </script>
            </body>
            </html>
        """.trimIndent()
        return newFixedLengthResponse(Response.Status.OK, "text/html", html)
    }

    inner class MjpegInputStream(private val clientIp: String) : InputStream() {
        private var streamClosed = false
        private var headerBytes: ByteArray? = null
        private var imageBytes: ByteArray? = null
        private var pos = 0
        private var readingHeader = true
        private var footerBytes: ByteArray? = null
        private var lastSentJpeg: ByteArray? = null

        override fun read(): Int {
            val bytes = ByteArray(1)
            val len = read(bytes, 0, 1)
            return if (len == -1) -1 else bytes[0].toInt() and 0xFF
        }

        override fun read(b: ByteArray, off: Int, len: Int): Int {
            if (streamClosed) return -1
            if (len == 0) return 0

            while (headerBytes == null && imageBytes == null && footerBytes == null) {
                if (streamClosed) return -1
                val frame = currentJpeg
                if (frame == null || frame === lastSentJpeg) {
                    try {
                        Thread.sleep(15)
                    } catch (e: InterruptedException) {
                        return -1
                    }
                    continue
                }
                lastSentJpeg = frame
                imageBytes = frame
                this@MjpegServer.framesSentInSec++
                val header = "--$boundary\r\nContent-Type: image/jpeg\r\nContent-Length: ${imageBytes!!.size}\r\n\r\n"
                headerBytes = header.toByteArray()
                footerBytes = "\r\n\r\n".toByteArray()
                pos = 0
                readingHeader = true
            }

            if (readingHeader) {
                val rem = headerBytes!!.size - pos
                val toRead = min(len, rem)
                System.arraycopy(headerBytes!!, pos, b, off, toRead)
                pos += toRead
                if (pos == headerBytes!!.size) {
                    readingHeader = false
                    pos = 0
                }
                return toRead
            } else if (imageBytes != null) {
                val rem = imageBytes!!.size - pos
                val toRead = min(len, rem)
                System.arraycopy(imageBytes!!, pos, b, off, toRead)
                pos += toRead
                if (pos == imageBytes!!.size) {
                    imageBytes = null
                    pos = 0
                }
                return toRead
            } else if (footerBytes != null) {
                val rem = footerBytes!!.size - pos
                val toRead = min(len, rem)
                System.arraycopy(footerBytes!!, pos, b, off, toRead)
                pos += toRead
                if (pos == footerBytes!!.size) {
                    footerBytes = null
                    headerBytes = null // signal next frame
                    pos = 0
                }
                return toRead
            }
            return -1
        }

        override fun close() {
            super.close()
            streamClosed = true
            onLog("[$clientIp] Client disconnected from /stream")
        }
    }
}
