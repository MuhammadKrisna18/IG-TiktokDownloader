package com.portofolio.mediagrabber.data.remote.instagram

import okio.ByteString.Companion.encodeUtf8
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FastDlHtmlParserTest {

    @Test
    fun extractTokens_returnsTokensWhenPresent() {
        val html = """
            <script>
            var k_url_search="https://fastdl.to/api/ajaxSearch";
            var k_exp="1796276570";
            var k_token="abc123def456";
            </script>
        """.trimIndent()

        val tokens = FastDlHtmlParser.extractTokens(html)
        assertNotNull(tokens)
        assertEquals("1796276570", tokens?.kExp)
        assertEquals("abc123def456", tokens?.kToken)
    }

    @Test
    fun resolveDirectUrl_decodesJwtTokenUrl() {
        val header = """{"alg":"HS256"}""".encodeUtf8().base64Url()
        val payload = """{"url":"https://scontent.cdninstagram.com/video.mp4","filename":"reel.mp4"}""".encodeUtf8().base64Url()
        val snapUrl = "https://dl.snapcdn.app/saveinsta?token=$header.$payload.sig"

        val resolved = FastDlHtmlParser.resolveDirectUrl(snapUrl)
        assertEquals("https://scontent.cdninstagram.com/video.mp4", resolved)
    }

    @Test
    fun parseMediaHtml_extractsVideoAndSkipsThumbnailButton() {
        val html = """
            <ul class="download-box">
                <li>
                    <div class="download-items">
                        <div class="download-items__thumb">
                            <img src="https://cdn.example.com/thumb.jpg" alt="FastDL.to">
                        </div>
                        <div class="download-items__btn dl-thumb">
                            <a href="https://cdn.example.com/thumb.jpg" title="Download Thumbnail">Download Thumbnail</a>
                        </div>
                        <div class="download-items__btn">
                            <a href="https://cdn.example.com/reel.mp4" title="Download Video">Download Video</a>
                        </div>
                    </div>
                </li>
            </ul>
        """.trimIndent()

        val parsed = FastDlHtmlParser.parseMediaHtml(html)
        assertEquals("https://cdn.example.com/thumb.jpg", parsed.thumbnailUrl)
        assertEquals(1, parsed.options.size)
        assertEquals("https://cdn.example.com/reel.mp4", parsed.options.first().downloadUrl)
        assertEquals("mp4", parsed.options.first().extension)
    }

    @Test
    fun stripHtml_removesTagsAndDecodesEntities() {
        val raw = "Error: Video is private. <a href=\"/en\"><b>Click</b></a> &amp; retry"
        val cleaned = FastDlHtmlParser.stripHtml(raw)
        assertTrue(!cleaned.contains("<"))
        assertEquals("Error: Video is private. Click & retry", cleaned)
    }
}
