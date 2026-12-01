package app.ourdays.data

/**
 * Built-in ad blocker for the third-party sites the app embeds (round 7:
 * games, Watch2Gether, the study room). The WebView asks [isAdUrl] for
 * every request and drops the ones that match.
 *
 * What it blocks: requests to ad-serving and tracking hosts, matched by
 * host suffix (so subdomains like pagead2.googlesyndication.com match
 * too). What it does NOT block: ads a site serves from its own host —
 * those are indistinguishable from the site itself.
 */
object AdBlock {

    private val blockedHosts = setOf(
        "doubleclick.net",
        "googlesyndication.com",
        "googleadservices.com",
        "googletagservices.com",
        "adsense.google.com",
        "amazon-adsystem.com",
        "ads.yahoo.com",
        "taboola.com",
        "outbrain.com",
        "criteo.com",
        "adsrvr.org",
        "moatads.com",
        "scorecardresearch.com",
        "adsafeprotected.com",
        "pubmatic.com",
        "rubiconproject.com",
        "adnxs.com",
        "serving-sys.com",
        "advangelists.com",
        "sharethrough.com",
        "triplelift.com",
        "openx.net",
        "smartadserver.com",
        "lijit.com",
        "zemanta.com",
        "mgid.com",
        "adform.net",
        "bidswitch.net",
        "casalemedia.com",
        "contextweb.com",
        "mathtag.com",
        "bluekai.com",
        "rlcdn.com",
        "demdex.net",
        "everesttech.net",
        "omtrdc.net",
        "2mdn.net",
    )

    /** True when [url] is a request to a blocked ad host. Pure, unit-tested. */
    fun isAdUrl(url: String): Boolean {
        val host = try {
            java.net.URI(url).host?.lowercase() ?: return false
        } catch (_: Exception) {
            return false
        }
        return blockedHosts.any { host == it || host.endsWith(".$it") }
    }
}
