package vn.nihongo.reader;

import com.google.firebase.auth.FirebaseToken;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

@Component
public class FirebaseTokenFilter extends OncePerRequestFilter {
    private final FirebaseAdminService firebase;
    public FirebaseTokenFilter(FirebaseAdminService firebase) { this.firebase = firebase; }

    @Override protected boolean shouldNotFilter(HttpServletRequest request) {
        return !request.getRequestURI().startsWith("/api/library");
    }

    @Override protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        if (!firebase.adminReady()) {
            response.sendError(503, "Firebase Admin chưa được cấu hình trên máy chủ.");
            return;
        }
        String header = request.getHeader("Authorization");
        if (header == null || !header.startsWith("Bearer ")) {
            response.sendError(401, "Vui lòng đăng nhập để dùng thư viện đồng bộ.");
            return;
        }
        FirebaseToken token;
        try {
            token = firebase.verify(header.substring(7).trim());
        } catch (Exception ex) {
            SecurityContextHolder.clearContext();
            response.sendError(401, "Phiên đăng nhập không hợp lệ hoặc đã hết hạn.");
            return;
        }
        var auth = new UsernamePasswordAuthenticationToken(token.getUid(), null,
                AuthorityUtils.createAuthorityList("ROLE_USER"));
        SecurityContextHolder.getContext().setAuthentication(auth);
        chain.doFilter(request, response);
    }
}

