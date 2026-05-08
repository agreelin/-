package com.xueji.service.impl;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.xueji.dto.web.WebSearchDTO;
import com.xueji.service.WebSearchService;
import com.xueji.vo.web.WebSearchResultVO;
import lombok.RequiredArgsConstructor;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;
import okhttp3.ResponseBody;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.parser.Parser;
import org.jsoup.select.Elements;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class WebSearchServiceImpl implements WebSearchService {

    private final OkHttpClient okHttpClient;
    private final ObjectMapper objectMapper;

    @Override
    public List<WebSearchResultVO> search(Long userId, WebSearchDTO dto) {
        int limit = dto.getLimit() == null ? 20 : Math.min(50, Math.max(1, dto.getLimit()));
        String engine = normalizeEngine(dto.getEngine());
        String keyword = dto.getKeyword().trim();

        try {
            if ("baidu".equals(engine)) {
                List<WebSearchResultVO> baiduJsonResults = parseBaiduJson(fetchBaiduJson(keyword), limit);
                if (!baiduJsonResults.isEmpty()) {
                    return baiduJsonResults;
                }
            }

            List<WebSearchResultVO> htmlResults = parseSearchResult(engine, fetchHtml(engine, keyword), limit);
            if (!htmlResults.isEmpty()) {
                return htmlResults;
            }

            if ("bing".equals(engine)) {
                List<WebSearchResultVO> bingRssResults = parseBingRss(fetchBingRss(keyword), limit);
                if (!bingRssResults.isEmpty()) {
                    return bingRssResults;
                }
            }

            if ("baidu".equals(engine)) {
                List<WebSearchResultVO> bingFallbackResults = parseBingRss(fetchBingRss(keyword), limit);
                if (!bingFallbackResults.isEmpty()) {
                    bingFallbackResults.forEach(item -> item.setEngine("baidu"));
                    return bingFallbackResults;
                }
            }

            return parseSearchResult("duckduckgo", fetchHtml("duckduckgo", keyword), limit);
        } catch (Exception exception) {
            return new ArrayList<>();
        }
    }

    private String normalizeEngine(String engine) {
        if (engine == null || engine.isBlank()) {
            return "duckduckgo";
        }
        String normalized = engine.trim().toLowerCase(Locale.ROOT);
        if ("baidu".equals(normalized) || "bing".equals(normalized) || "duckduckgo".equals(normalized)) {
            return normalized;
        }
        return "duckduckgo";
    }

    private String fetchHtml(String engine, String keyword) throws IOException {
        String encodedKeyword = URLEncoder.encode(keyword, StandardCharsets.UTF_8);
        String url = switch (engine) {
            case "baidu" -> "https://www.baidu.com/s?wd=" + encodedKeyword;
            case "bing" -> "https://www.bing.com/search?q=" + encodedKeyword;
            default -> "https://duckduckgo.com/html/?q=" + encodedKeyword;
        };

        Request request = buildRequest(url);
        try (Response response = okHttpClient.newCall(request).execute()) {
            if (!response.isSuccessful()) {
                return "";
            }
            ResponseBody body = response.body();
            return body == null ? "" : body.string();
        }
    }

    private String fetchBingRss(String keyword) throws IOException {
        String encodedKeyword = URLEncoder.encode(keyword, StandardCharsets.UTF_8);
        String url = "https://www.bing.com/search?format=rss&q=" + encodedKeyword;
        Request request = buildRequest(url);
        try (Response response = okHttpClient.newCall(request).execute()) {
            if (!response.isSuccessful() || response.body() == null) {
                return "";
            }
            return response.body().string();
        }
    }

    private String fetchBaiduJson(String keyword) throws IOException {
        String encodedKeyword = URLEncoder.encode(keyword, StandardCharsets.UTF_8);
        String url = "https://www.baidu.com/s?wd=" + encodedKeyword + "&tn=json&rn=10";
        Request request = buildRequest(url);
        try (Response response = okHttpClient.newCall(request).execute()) {
            if (!response.isSuccessful() || response.body() == null) {
                return "";
            }
            return response.body().string();
        }
    }

    private Request buildRequest(String url) {
        return new Request.Builder()
                .url(url)
                .header("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/123.0.0.0 Safari/537.36")
                .header("Accept", "text/html,application/xhtml+xml,application/xml;q=0.9,*/*;q=0.8")
                .header("Accept-Language", "zh-CN,zh;q=0.9,en;q=0.8")
                .get()
                .build();
    }

    private List<WebSearchResultVO> parseSearchResult(String engine, String html, int limit) {
        if (html == null || html.isBlank()) {
            return new ArrayList<>();
        }
        if ("baidu".equals(engine) && html.contains("百度安全验证")) {
            return new ArrayList<>();
        }

        Document document = Jsoup.parse(html);
        List<WebSearchResultVO> result = new ArrayList<>();
        Set<String> deduplicate = new HashSet<>();

        switch (engine) {
            case "baidu" -> parseBaidu(document, result, deduplicate, limit);
            case "bing" -> parseBing(document, result, deduplicate, limit);
            default -> parseDuckDuckGo(document, result, deduplicate, limit);
        }
        return result;
    }

    private List<WebSearchResultVO> parseBingRss(String rss, int limit) {
        if (rss == null || rss.isBlank()) {
            return new ArrayList<>();
        }
        Document document = Jsoup.parse(rss, "", Parser.xmlParser());
        Elements items = document.select("item");
        List<WebSearchResultVO> result = new ArrayList<>();
        Set<String> deduplicate = new HashSet<>();
        for (Element item : items) {
            if (result.size() >= limit) {
                break;
            }
            String title = item.selectFirst("title") == null ? "" : item.selectFirst("title").text();
            String url = item.selectFirst("link") == null ? "" : item.selectFirst("link").text();
            String snippet = item.selectFirst("description") == null ? "" : item.selectFirst("description").text();
            appendResult(result, deduplicate, title, url, snippet, "bing");
        }
        return result;
    }

    private List<WebSearchResultVO> parseBaiduJson(String json, int limit) {
        if (json == null || json.isBlank()) {
            return new ArrayList<>();
        }
        List<WebSearchResultVO> result = new ArrayList<>();
        Set<String> deduplicate = new HashSet<>();
        try {
            JsonNode root = objectMapper.readTree(json);
            JsonNode entries = root.path("feed").path("entry");
            if (!entries.isArray()) {
                return result;
            }
            for (JsonNode entry : entries) {
                if (result.size() >= limit) {
                    break;
                }
                String title = entry.path("title").asText("");
                String url = entry.path("url").asText("");
                String snippet = entry.path("abs").asText("");
                appendResult(result, deduplicate, title, url, snippet, "baidu");
            }
        } catch (Exception ignored) {
            return new ArrayList<>();
        }
        return result;
    }

    private void parseDuckDuckGo(Document document, List<WebSearchResultVO> result, Set<String> deduplicate, int limit) {
        Elements items = document.select("div.result");
        for (Element item : items) {
            if (result.size() >= limit) {
                break;
            }
            Element titleElement = item.selectFirst("a.result__a");
            Element snippetElement = item.selectFirst("a.result__snippet, .result__snippet");
            if (titleElement == null) {
                continue;
            }
            String title = titleElement.text();
            String rawUrl = titleElement.attr("href");
            String url = decodeDuckDuckGoUrl(rawUrl);
            String snippet = snippetElement == null ? "" : snippetElement.text();
            appendResult(result, deduplicate, title, url, snippet, "duckduckgo");
        }
    }

    private void parseBing(Document document, List<WebSearchResultVO> result, Set<String> deduplicate, int limit) {
        Elements items = document.select("li.b_algo, .algo");
        for (Element item : items) {
            if (result.size() >= limit) {
                break;
            }
            Element titleElement = item.selectFirst("h2 a, .b_title a, a[href]");
            Element snippetElement = item.selectFirst(".b_caption p, .b_lineclamp2, p");
            if (titleElement == null) {
                continue;
            }
            String title = titleElement.text();
            String url = titleElement.absUrl("href");
            if (url.isBlank()) {
                url = titleElement.attr("href");
            }
            String snippet = snippetElement == null ? "" : snippetElement.text();
            appendResult(result, deduplicate, title, url, snippet, "bing");
        }
    }

    private void parseBaidu(Document document, List<WebSearchResultVO> result, Set<String> deduplicate, int limit) {
        Elements items = document.select("div.result, div.c-container, .result-op");
        for (Element item : items) {
            if (result.size() >= limit) {
                break;
            }
            Element titleElement = item.selectFirst("h3 a, .c-title a");
            if (titleElement == null) {
                continue;
            }
            Element snippetElement = item.selectFirst(".c-abstract, .content-right_8Zs40, .c-span-last, .c-font-normal");
            String title = titleElement.text();
            String url = titleElement.absUrl("href");
            if (url.isBlank()) {
                url = titleElement.attr("href");
            }
            String snippet = snippetElement == null ? "" : snippetElement.text();
            appendResult(result, deduplicate, title, url, snippet, "baidu");
        }
    }

    private void appendResult(
            List<WebSearchResultVO> result,
            Set<String> deduplicate,
            String title,
            String url,
            String snippet,
            String engine
    ) {
        if (title == null || title.isBlank() || url == null || url.isBlank()) {
            return;
        }
        String deduplicateKey = title + "::" + url;
        if (deduplicate.contains(deduplicateKey)) {
            return;
        }
        deduplicate.add(deduplicateKey);

        WebSearchResultVO item = new WebSearchResultVO();
        item.setTitle(title);
        item.setUrl(url.startsWith("//") ? "https:" + url : url);
        item.setSnippet(snippet == null ? "" : snippet);
        item.setEngine(engine);
        result.add(item);
    }

    private String decodeDuckDuckGoUrl(String url) {
        if (url == null || url.isBlank()) {
            return "";
        }
        if (!url.contains("duckduckgo.com/l/?")) {
            return url.startsWith("//") ? "https:" + url : url;
        }

        int start = url.indexOf("uddg=");
        if (start < 0) {
            return url;
        }
        String encoded = url.substring(start + 5);
        int andIndex = encoded.indexOf('&');
        if (andIndex >= 0) {
            encoded = encoded.substring(0, andIndex);
        }
        return java.net.URLDecoder.decode(encoded, StandardCharsets.UTF_8);
    }
}
