package vn.nihongo.reader;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.HashMap;
import java.util.Map;

@RestController
public class FirebaseAuthController {
    private final FirebaseAdminService firebase;
    public FirebaseAuthController(FirebaseAdminService firebase) { this.firebase = firebase; }

    @GetMapping("/api/auth/config")
    public Map<String, Object> config() {
        Map<String, Object> result = new HashMap<>(firebase.publicConfig());
        result.put("configured", firebase.webConfigReady());
        result.put("adminConfigured", firebase.adminReady());
        return result;
    }
}

