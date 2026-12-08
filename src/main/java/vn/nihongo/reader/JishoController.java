package vn.nihongo.reader;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.concurrent.ConcurrentHashMap;

@RestController
public class JishoController {
    private static final Duration CACHE_TTL = Duration.ofMinutes(3);
    private static final Duration EXAMPLE_CACHE_TTL = Duration.ofHours(1);
    private final ObjectMapper mapper;
    private final HttpClient http = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(5)).followRedirects(HttpClient.Redirect.NORMAL).build();
    private final ConcurrentHashMap<String, CachedResponse> cache = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<String, CachedExample> exampleCache = new ConcurrentHashMap<>();

    public JishoController(ObjectMapper mapper) { this.mapper = mapper; }

    @GetMapping(value = "/api/jisho", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<String> search(@RequestParam String keyword) {
        String q = validateKeyword(keyword);
        CachedResponse saved = cache.get(q);
        if (saved != null && saved.createdAt().plus(CACHE_TTL).isAfter(Instant.now()))
            return ResponseEntity.ok().contentType(MediaType.APPLICATION_JSON).body(saved.json());
        try {
            String encoded = URLEncoder.encode(q, StandardCharsets.UTF_8);
            HttpRequest request = HttpRequest.newBuilder(URI.create("https://jisho.org/api/v1/search/words?keyword=" + encoded))
                    .timeout(Duration.ofSeconds(9)).header("Accept", "application/json")
                    .header("User-Agent", "NihongoReader/1.0 (local learning app)").GET().build();
            HttpResponse<String> response = http.send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            if (response.statusCode() != 200) throw new IllegalStateException("Jisho returned HTTP " + response.statusCode());
            JsonNode parsed = mapper.readTree(response.body());
            if (parsed == null || !parsed.has("data")) throw new IllegalStateException("Jisho returned an invalid response");
            String body = mapper.writeValueAsString(parsed);
            cache.put(q, new CachedResponse(body, Instant.now()));
            return ResponseEntity.ok().contentType(MediaType.APPLICATION_JSON).body(body);
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new ResponseStatusException(HttpStatus.GATEWAY_TIMEOUT, "Jisho request interrupted", ex);
        } catch (Exception ex) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Could not reach Jisho: " + ex.getMessage(), ex);
        }
    }

    @GetMapping(value = "/api/examples", produces = MediaType.APPLICATION_JSON_VALUE)
    public SentenceExample example(@RequestParam String keyword) {
        String q = validateKeyword(keyword);
        CachedExample cached = exampleCache.get(q);
        if (cached != null && cached.createdAt().plus(EXAMPLE_CACHE_TTL).isAfter(Instant.now()))
            return cached.example();
        try {
            String encoded = URLEncoder.encode(q, StandardCharsets.UTF_8);
            URI uri = URI.create("https://api.tatoeba.org/v1/sentences?lang=jpn&q=" + encoded
                    + "&sort=relevance&limit=8&showtrans:lang=eng");
            HttpRequest request = HttpRequest.newBuilder(uri).timeout(Duration.ofSeconds(9))
                    .header("Accept", "application/json")
                    .header("User-Agent", "NihongoReader/1.0 (local Japanese study app)").GET().build();
            HttpResponse<String> response = http.send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            if (response.statusCode() != 200) throw new IllegalStateException("Tatoeba returned HTTP " + response.statusCode());
            JsonNode root = mapper.readTree(response.body());
            JsonNode results = root.path("data");
            if (!results.isArray()) results = root.path("results");
            for (JsonNode sentence : results) {
                String japanese = sentence.path("text").asText("");
                JsonNode translation = findEnglish(sentence.path("translations"));
                if (japanese.isBlank() || translation == null) continue;
                long id = sentence.path("id").asLong();
                String username = sentence.path("user").path("username").asText(
                        sentence.path("username").asText("Tatoeba contributor"));
                SentenceExample example = new SentenceExample(japanese, translation.path("text").asText(""),
                        "Tatoeba · " + username + " · https://tatoeba.org/en/sentences/show/" + id);
                exampleCache.put(q, new CachedExample(example, Instant.now()));
                return example;
            }
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "No Japanese-English example found");
        } catch (ResponseStatusException ex) {
            throw ex;
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new ResponseStatusException(HttpStatus.GATEWAY_TIMEOUT, "Tatoeba request interrupted", ex);
        } catch (Exception ex) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Could not retrieve a Tatoeba example: " + ex.getMessage(), ex);
        }
    }

    private static JsonNode findEnglish(JsonNode node) {
        if (node == null || node.isMissingNode()) return null;
        if (node.isObject() && "eng".equals(node.path("lang").asText()) && !node.path("text").asText("").isBlank())
            return node;
        if (node.isContainerNode()) {
            for (JsonNode child : node) {
                JsonNode found = findEnglish(child);
                if (found != null) return found;
            }
        }
        return null;
    }

    private static String validateKeyword(String keyword) {
        String q = keyword == null ? "" : keyword.trim();
        if (q.isEmpty() || q.length() > 120)
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "keyword must be 1 to 120 characters");
        return q;
    }

    private record CachedResponse(String json, Instant createdAt) {}
    private record CachedExample(SentenceExample example, Instant createdAt) {}
    public record SentenceExample(String japanese, String english, String source) {}
}
