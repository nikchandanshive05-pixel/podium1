package app.podiumpodcasts.podium.api.apple

import app.podiumpodcasts.podium.api.NetworkClient
import app.podiumpodcasts.podium.api.apple.route.Lookup
import app.podiumpodcasts.podium.api.apple.route.Search
import app.podiumpodcasts.podium.api.apple.route.TopPodcasts
import io.ktor.client.HttpClient

class ApplePodcastClient {

    val httpClient: HttpClient
        get() = NetworkClient.jsonKtorClient

    val lookup = Lookup(this)
    val search = Search(this)
    val topPodcasts = TopPodcasts(this)

}