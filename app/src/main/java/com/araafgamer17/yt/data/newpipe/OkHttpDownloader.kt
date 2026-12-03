package com.araafgamer17.yt.data.newpipe

import okhttp3.Cookie
import okhttp3.CookieJar
import okhttp3.HttpUrl
import okhttp3.OkHttpClient
import okhttp3.RequestBody.Companion.toRequestBody
import org.schabi.newpipe.extractor.downloader.Downloader
import org.schabi.newpipe.extractor.downloader.Request
import org.schabi.newpipe.extractor.downloader.Response
import org.schabi.newpipe.extractor.exceptions.ReCaptchaException
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

class OkHttpDownloader(
    private val client: OkHttpClient = sharedClient
) : Downloader() {

    override fun execute(request: Request): Response {
        val httpMethod = request.httpMethod()
        val url = request.url()
        val headers = request.headers()
        val dataToSend = request.dataToSend()

        val requestBody = when {
            dataToSend != null -> dataToSend.toRequestBody(null)
            httpMethod.equals("POST", ignoreCase = true) ||
                httpMethod.equals("PUT", ignoreCase = true) -> ByteArray(0).toRequestBody(null)
            else -> null
        }

        val builder = okhttp3.Request.Builder()
            .method(httpMethod, requestBody)
            .url(url)
            .addHeader("User-Agent", USER_AGENT)

        if (url.contains("youtube.com", ignoreCase = true)) {
            builder.addHeader("Cookie", YOUTUBE_CONSENT_COOKIE)
        }

        headers.forEach { (headerName, headerValues) ->
            builder.removeHeader(headerName)
            headerValues.forEach { value ->
                builder.addHeader(headerName, value)
            }
        }

        client.newCall(builder.build()).execute().use { response ->
            if (response.code == 429) {
                throw ReCaptchaException("reCaptcha Challenge requested", url)
            }

            val bodyString = response.body?.string().orEmpty()
            val latestUrl = response.request.url.toString()

            return Response(
                response.code,
                response.message,
                response.headers.toMultimap(),
                bodyString,
                latestUrl
            )
        }
    }

    companion object {
        const val USER_AGENT =
            "Mozilla/5.0 (Windows NT 10.0; Win64; x64; rv:140.0) Gecko/20100101 Firefox/140.0"

        // Standard NewPipe YouTube EU consent bypass cookie
        const val YOUTUBE_CONSENT_COOKIE = "SOCS=CAI"

        private val inMemoryCookieJar = object : CookieJar {
            private val cookieStore = ConcurrentHashMap<String, MutableList<Cookie>>()

            override fun saveFromResponse(url: HttpUrl, cookies: List<Cookie>) {
                val list = cookieStore.getOrPut(url.host) { mutableListOf() }
                synchronized(list) {
                    cookies.forEach { incoming ->
                        list.removeAll { it.name == incoming.name }
                        list.add(incoming)
                    }
                }
            }

            override fun loadForRequest(url: HttpUrl): List<Cookie> {
                val now = System.currentTimeMillis()
                return cookieStore[url.host]?.let { list ->
                    synchronized(list) {
                        list.filter { it.expiresAt >= now }
                    }
                } ?: emptyList()
            }
        }

        // Single shared OkHttpClient used by NewPipeExtractor, Media3 OkHttpDataSource, and VideoDownloadManager
        val sharedClient: OkHttpClient by lazy {
            OkHttpClient.Builder()
                .cookieJar(inMemoryCookieJar)
                .readTimeout(30, TimeUnit.SECONDS)
                .connectTimeout(20, TimeUnit.SECONDS)
                .followRedirects(true)
                .followSslRedirects(true)
                .build()
        }
    }
}
