package org.toursalesmanager.gui.helper;

import org.mindrot.jbcrypt.BCrypt;
import org.toursalesmanager.config.AppConfig;

import java.security.SecureRandom;

public final class PasswordUtil {
    // Bỏ các ký tự dễ nhầm (0/O, 1/l/I) để nhân viên đọc mật khẩu được cấp không bị sai
    private static final String PASSWORD_CHARS = "ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnpqrstuvwxyz23456789";
    private static final int GENERATED_PASSWORD_LENGTH = 10;
    private static final SecureRandom RANDOM = new SecureRandom();

    private PasswordUtil(){

    }

    /**
     * Mật khẩu ban đầu cho tài khoản nhân viên mới: account.default.password nếu có cấu hình,
     * nếu không thì sinh ngẫu nhiên cho từng tài khoản.
     */
    public static String newStaffPassword() {
        String configured = AppConfig.defaultStaffPassword();
        if (!configured.isEmpty()) {
            return configured;
        }
        StringBuilder password = new StringBuilder(GENERATED_PASSWORD_LENGTH);
        for (int i = 0; i < GENERATED_PASSWORD_LENGTH; i++) {
            password.append(PASSWORD_CHARS.charAt(RANDOM.nextInt(PASSWORD_CHARS.length())));
        }
        return password.toString();
    }

    // hash password when create account
    public static String hash(String plainPassword){
        return BCrypt.hashpw(plainPassword, BCrypt.gensalt(AppConfig.bcryptRounds()));
    }

    // check pass when login
    public static boolean matches(String plainPassword, String hashedPassword){
        if (plainPassword == null || !isBCryptHash(hashedPassword)) {
            return false;
        }
        try {
            return BCrypt.checkpw(plainPassword, hashedPassword);
        } catch (IllegalArgumentException e) {
            return false;
        }
    }

    public static boolean isBCryptHash(String value) {
        return value != null
                && value.matches("^\\$2[aby]\\$\\d{2}\\$[./A-Za-z0-9]{53}$");
    }

}
