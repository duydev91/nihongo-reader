package vn.nihongo.reader;

import com.google.auth.oauth2.GoogleCredentials;
import com.google.cloud.firestore.Firestore;
import com.google.firebase.FirebaseApp;
import com.google.firebase.FirebaseOptions;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseToken;
import com.google.firebase.cloud.FirestoreClient;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.util.Map;

@Service
public class FirebaseAdminService {
    private final FirebaseApp app;
    private final String apiKey;
    private final String authDomain;
    private final String projectId;
    private final String appId;

    public FirebaseAdminService(
            @Value("${FIREBASE_SERVICE_ACCOUNT_JSON:}") String serviceAccountJson,
            @Value("${FIREBASE_PROJECT_ID:}") String projectId,
            @Value("${FIREBASE_API_KEY:}") String apiKey,
            @Value("${FIREBASE_AUTH_DOMAIN:}") String authDomain,
            @Value("${FIREBASE_APP_ID:}") String appId) throws Exception {
        this.projectId = projectId;
        this.apiKey = apiKey;
        this.authDomain = authDomain;
        this.appId = appId;
        if (serviceAccountJson == null || serviceAccountJson.isBlank()) {
            this.app = null;
        } else {
            GoogleCredentials credentials = GoogleCredentials.fromStream(
                    new ByteArrayInputStream(serviceAccountJson.getBytes(StandardCharsets.UTF_8)));
            FirebaseOptions.Builder optionsBuilder = FirebaseOptions.builder().setCredentials(credentials);
            if (!projectId.isBlank()) optionsBuilder.setProjectId(projectId);
            FirebaseOptions options = optionsBuilder.build();
            this.app = FirebaseApp.initializeApp(options, "nihongo-reader");
        }
    }

    public boolean webConfigReady() { return !apiKey.isBlank() && !authDomain.isBlank() && !projectId.isBlank() && !appId.isBlank(); }
    public boolean adminReady() { return app != null; }
    public Map<String, String> publicConfig() {
        return Map.of("apiKey", apiKey, "authDomain", authDomain, "projectId", projectId, "appId", appId);
    }
    public FirebaseToken verify(String idToken) throws Exception {
        if (app == null) throw new IllegalStateException("Firebase Admin is not configured");
        return FirebaseAuth.getInstance(app).verifyIdToken(idToken);
    }
    public Firestore firestore() {
        if (app == null) throw new IllegalStateException("Firebase Admin is not configured");
        return FirestoreClient.getFirestore(app);
    }
}

