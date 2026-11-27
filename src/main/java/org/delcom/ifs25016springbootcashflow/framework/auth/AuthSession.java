package org.delcom.ifs25016springbootcashflow.framework.auth;

import org.delcom.ifs25016springbootcashflow.domain.entity.User;
import org.delcom.ifs25016springbootcashflow.domain.repository.IUserRepository;
import com.vaadin.flow.server.VaadinRequest;
import com.vaadin.flow.server.VaadinService;
import com.vaadin.flow.server.VaadinSession;
import com.vaadin.flow.server.WrappedSession;
import jakarta.servlet.http.Cookie;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.Optional;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

/**
 * Sesi login: VaadinSession + HTTP session + cookie bertanda tangan (HMAC).
 * LOGGED_OUT_KEY mencegah user "hidup lagi" dari cookie/session setelah logout.
 */
public final class AuthSession {

    public static final String USER_ID_KEY = "cashflow.userId";
    public static final String LOGGED_OUT_KEY = "cashflow.loggedOut";
    private static final String COOKIE_NAME = "cashflow_uid";
    private static final int COOKIE_MAX_AGE = 8 * 60 * 60;

    private static volatile byte[] secret = "dev-secret-ganti-lewat-COOKIE_SECRET".getBytes(StandardCharsets.UTF_8);

    private AuthSession() {
    }

    public static void configure(String cookieSecret) {
        secret = cookieSecret.getBytes(StandardCharsets.UTF_8);
    }

    public static void login(User user) {
        VaadinSession vaadinSession = VaadinSession.getCurrent();
        vaadinSession.setAttribute(USER_ID_KEY, user.id());
        vaadinSession.setAttribute(LOGGED_OUT_KEY, Boolean.FALSE);
        WrappedSession http = vaadinSession.getSession();
        http.setAttribute(USER_ID_KEY, user.id());
        http.setAttribute(LOGGED_OUT_KEY, Boolean.FALSE);
        writeCookie(sign(user.id()), COOKIE_MAX_AGE);
    }

    public static void logout() {
        VaadinSession vaadinSession = VaadinSession.getCurrent();
        vaadinSession.setAttribute(USER_ID_KEY, null);
        vaadinSession.setAttribute(LOGGED_OUT_KEY, Boolean.TRUE);
        WrappedSession http = vaadinSession.getSession();
        http.removeAttribute(USER_ID_KEY);
        http.setAttribute(LOGGED_OUT_KEY, Boolean.TRUE);
        writeCookie("", 0);
    }

    /** Pengguna yang sedang login, dipulihkan dari HTTP session/cookie bila perlu (refresh halaman). */
    public static Optional<User> currentUser(IUserRepository users) {
        VaadinSession vaadinSession = VaadinSession.getCurrent();
        if (vaadinSession == null) {
            return Optional.empty();
        }
        Integer id = (Integer) vaadinSession.getAttribute(USER_ID_KEY);
        if (id == null && !isLoggedOut(vaadinSession)) {
            id = (Integer) vaadinSession.getSession().getAttribute(USER_ID_KEY);
            if (id == null) {
                id = idFromCookie();
            }
        }
        if (id == null) {
            return Optional.empty();
        }
        try {
            User user = users.findById(id);
            vaadinSession.setAttribute(USER_ID_KEY, id);
            return Optional.of(user);
        } catch (Exception e) {
            return Optional.empty();
        }
    }

    private static boolean isLoggedOut(VaadinSession vaadinSession) {
        return Boolean.TRUE.equals(vaadinSession.getAttribute(LOGGED_OUT_KEY))
                || Boolean.TRUE.equals(vaadinSession.getSession().getAttribute(LOGGED_OUT_KEY));
    }

    private static Integer idFromCookie() {
        VaadinRequest request = VaadinRequest.getCurrent();
        if (request == null || request.getCookies() == null) {
            return null;
        }
        for (Cookie cookie : request.getCookies()) {
            if (COOKIE_NAME.equals(cookie.getName())) {
                return verify(cookie.getValue());
            }
        }
        return null;
    }

    private static void writeCookie(String value, int maxAge) {
        if (VaadinService.getCurrentResponse() == null) {
            return;
        }
        Cookie cookie = new Cookie(COOKIE_NAME, value);
        cookie.setPath("/");
        cookie.setHttpOnly(true);
        cookie.setMaxAge(maxAge);
        VaadinService.getCurrentResponse().addCookie(cookie);
    }

    static String sign(int id) {
        return id + "." + hmac(Integer.toString(id));
    }

    static Integer verify(String value) {
        if (value == null) {
            return null;
        }
        int dot = value.indexOf('.');
        if (dot <= 0) {
            return null;
        }
        String idPart = value.substring(0, dot);
        String expected = hmac(idPart);
        if (!MessageDigest.isEqual(expected.getBytes(StandardCharsets.UTF_8),
                value.substring(dot + 1).getBytes(StandardCharsets.UTF_8))) {
            return null;
        }
        try {
            return Integer.valueOf(idPart);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private static String hmac(String data) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(secret, "HmacSHA256"));
            return HexFormat.of().formatHex(mac.doFinal(data.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception e) {
            throw new IllegalStateException("HMAC tidak tersedia", e);
        }
    }
}
