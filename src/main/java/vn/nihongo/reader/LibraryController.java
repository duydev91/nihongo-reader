package vn.nihongo.reader;

import com.google.cloud.firestore.CollectionReference;
import com.google.cloud.firestore.DocumentSnapshot;
import com.google.cloud.firestore.QueryDocumentSnapshot;
import com.google.cloud.firestore.WriteBatch;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

@RestController
@RequestMapping("/api/library")
public class LibraryController {
    private static final int MAX_WORDS = 400;
    private final FirebaseAdminService firebase;
    public LibraryController(FirebaseAdminService firebase) { this.firebase = firebase; }

    @GetMapping
    public List<Map<String, Object>> get(Authentication authentication) {
        try {
            CollectionReference words = collection(authentication);
            List<Map<String, Object>> result = new ArrayList<>();
            for (DocumentSnapshot doc : words.get().get(20, TimeUnit.SECONDS).getDocuments()) {
                Map<String, Object> item = new HashMap<>(doc.getData() == null ? Map.of() : doc.getData());
                item.put("id", doc.getId());
                result.add(item);
            }
            return result;
        } catch (Exception ex) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Không đọc được thư viện Firestore.", ex);
        }
    }

    @PutMapping
    public Map<String, Object> replace(Authentication authentication, @RequestBody List<Map<String, Object>> input) {
        if (input == null || input.size() > MAX_WORDS)
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Thư viện tối đa " + MAX_WORDS + " từ mỗi tài khoản.");
        try {
            CollectionReference collection = collection(authentication);
            List<QueryDocumentSnapshot> old = collection.get().get(20, TimeUnit.SECONDS).getDocuments();
            var firestore = firebase.firestore();
            Map<String, Map<String, Object>> desired = new LinkedHashMap<>();
            for (Map<String, Object> source : input) {
                String id = String.valueOf(source.getOrDefault("id", UUID.randomUUID().toString()));
                if (!id.matches("[A-Za-z0-9_-]{1,100}")) id = UUID.randomUUID().toString();
                Map<String, Object> word = new HashMap<>();
                word.put("kanji", text(source, "kanji", 100));
                word.put("yomikata", text(source, "yomikata", 200));
                word.put("imi", text(source, "imi", 4000));
                word.put("tsukaikata", text(source, "tsukaikata", 4000));
                desired.put(id, word);
            }
            List<QueryDocumentSnapshot> stale = old.stream().filter(doc -> !desired.containsKey(doc.getId())).toList();
            for (int start = 0; start < stale.size(); start += 450) {
                WriteBatch deleteBatch = firestore.batch();
                stale.subList(start, Math.min(start + 450, stale.size())).forEach(doc -> deleteBatch.delete(doc.getReference()));
                deleteBatch.commit().get(20, TimeUnit.SECONDS);
            }
            List<Map.Entry<String, Map<String, Object>>> entries = new ArrayList<>(desired.entrySet());
            for (int start = 0; start < entries.size(); start += 450) {
                WriteBatch batch = firestore.batch();
                for (Map.Entry<String, Map<String, Object>> entry : entries.subList(start, Math.min(start + 450, entries.size())))
                    batch.set(collection.document(entry.getKey()), entry.getValue());
                batch.commit().get(20, TimeUnit.SECONDS);
            }
            return Map.of("saved", desired.size());
        } catch (Exception ex) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Không lưu được thư viện Firestore.", ex);
        }
    }

    private CollectionReference collection(Authentication authentication) {
        String uid = String.valueOf(authentication.getPrincipal());
        return firebase.firestore().collection("users").document(uid).collection("words");
    }
    private static String text(Map<String, Object> source, String key, int max) {
        Object value = source.get(key);
        String text = value == null ? "" : value.toString().trim();
        return text.length() <= max ? text : text.substring(0, max);
    }
}

