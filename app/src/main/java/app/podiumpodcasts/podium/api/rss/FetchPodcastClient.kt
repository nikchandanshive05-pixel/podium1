package app.podiumpodcasts.podium.api.rss

import app.podiumpodcasts.podium.api.NetworkClient
import com.prof18.rssparser.RssParser
import com.prof18.rssparser.model.RssChannel
import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.statement.bodyAsBytes
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

interface FetchPodcastClientResult {
    data class Success(
        val rssChannel: RssChannel,
        val fileSize: Long,
        val lastModified: String,
        val eTag: String,
        val contentLength: String
    ) : FetchPodcastClientResult

    class Unchanged(
        val reason: String
    ) : FetchPodcastClientResult

    data class Failure(val e: Exception) : FetchPodcastClientResult
}

class FetchPodcastClient(
    val client: HttpClient = NetworkClient.baseKtorClient
) {
    suspend fun fetch(
        origin: String,
        lastModified: String,
        eTag: String,
        contentLength: String
    ): FetchPodcastClientResult {
        try {
            return get(
                origin = origin,
                lastModified = lastModified.takeIf { it.isNotBlank() },
                eTag = eTag.takeIf { it.isNotBlank() },
                previousContentLength = contentLength.takeIf { it.isNotBlank() }
            )
        } catch(e: CancellationException) {
            throw e
        } catch(e: Exception) {
            e.printStackTrace()
            return FetchPodcastClientResult.Failure(e)
        }
    }

    private suspend fun get(
        origin: String,
        lastModified: String? = null,
        eTag: String? = null,
        previousContentLength: String? = null
    ): FetchPodcastClientResult {
        val response = client.get(origin) {
            eTag?.let { header(HttpHeaders.IfNoneMatch, it) }
            lastModified?.let { header(HttpHeaders.IfModifiedSince, it) }
        }

        if(response.status == HttpStatusCode.NotModified) {
            return FetchPodcastClientResult.Unchanged("ETAG or LAST-MODIFIED get")
        }

        if(response.status != HttpStatusCode.OK) {
            throw Exception("UNHANDLED STATUS CODE ${response.status}")
        }

        val newContentLength = response.headers[HttpHeaders.ContentLength]
        if(previousContentLength != null &&
            previousContentLength == newContentLength &&
            newContentLength.length > 2
        ) {
            return FetchPodcastClientResult.Unchanged("content-length equal, $newContentLength")
        }

        val bytes = response.bodyAsBytes()
        val rssChannel = withContext(Dispatchers.Default) {
            RssParser().parse(bytes.decodeToString())
        }

        return FetchPodcastClientResult.Success(
            rssChannel = rssChannel,
            fileSize = bytes.size.toLong(),
            eTag = response.headers[HttpHeaders.ETag] ?: "",
            lastModified = response.headers[HttpHeaders.LastModified] ?: "",
            contentLength = newContentLength ?: ""
        )
    }

    suspend fun fetchNoCache(
        origin: String
    ): FetchPodcastClientResult {
        return try {
            get(
                origin = origin
            )
        } catch(e: CancellationException) {
            throw e
        } catch(e: Exception) {
            e.printStackTrace()
            FetchPodcastClientResult.Failure(e)
        }
    }

}