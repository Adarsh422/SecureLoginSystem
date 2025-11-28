import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

public class AuthService {
    private Map<String, User> users;
    private DataService dataService;

    public AuthService(DataService dataService, Map<String, User> users) {
        this.dataService = dataService;
        this.users = users;
    }

    public String hashPassword(String plain) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] hashBytes = md.digest(plain.getBytes());
            StringBuilder sb = new StringBuilder();
            for (byte b : hashBytes) {
                sb.append(String.format("%02x", b));
            }
            return sb.toString();
        } catch (NoSuchAlgorithmException e) {
            throw new RuntimeException("SHA-256 algorithm not found", e);
        }
    }

    public boolean signup(String username, String password, String role) {
        if (users.containsKey(username)) {
            return false;
        }
        String passwordHash = hashPassword(password);
        User user = new User(username, passwordHash, role);
        users.put(username, user);
        dataService.saveUsers(users);
        return true;
    }

    public User login(String username, String password) {
        User user = users.get(username);
        if (user == null) {
            System.out.println("Invalid username or password.");
            return null;
        }
        
        if (user.isLocked()) {
            System.out.println("Account is locked! Contact admin.");
            return null;
        }
        
        String passwordHash = hashPassword(password);
        if (user.getPasswordHash().equals(passwordHash)) {
            user.setLocked(false);
            user.setFailedAttempts(0);
            user.incrementTotalLogins();
            user.setLastLogin(LocalDateTime.now().toString());
            user.setLastActionTime(System.currentTimeMillis());
            dataService.saveUsers(users);
            return user;
        } else {
            user.incrementFailedAttempts();
            if (user.getFailedAttempts() >= 3) {
                user.setLocked(true);
                System.out.println("Account locked after 3 failed attempts!");
            } else {
                System.out.println("Invalid password. " + (3 - user.getFailedAttempts()) + " attempts left.");
            }
            dataService.saveUsers(users);
            return null;
        }
    }

    public Map<String, User> getAllUsers() {
        return new HashMap<>(users);
    }

    public boolean unlockAccount(String username) {
        User user = users.get(username);
        if (user == null || !user.isLocked()) {
            return false;
        }
        user.setLocked(false);
        dataService.saveUsers(users);
        return true;
    }

    public Map<String, User> getLockedUsers() {
        Map<String, User> lockedUsers = new HashMap<>();
        for (Map.Entry<String, User> entry : users.entrySet()) {
            if (entry.getValue().isLocked()) {
                lockedUsers.put(entry.getKey(), entry.getValue());
            }
        }
        return lockedUsers;
    }

    public boolean changePassword(String username, String oldPassword, String newPassword) {
        User user = users.get(username);
        if (user == null) {
            System.out.println("User not found.");
            return false;
        }
        if (newPassword == null || newPassword.trim().isEmpty()) {
            System.out.println("New password cannot be empty.");
            return false;
        }
        if (!verifyPassword(user, oldPassword)) {
            System.out.println("Current password is incorrect.");
            return false;
        }
        if (verifyPassword(user, newPassword)) {
            System.out.println("New password must be different from the current password.");
            return false;
        }

        String newHash = hashPassword(newPassword);
        user.setPasswordHash(newHash);
        user.setFailedAttempts(0);
        dataService.saveUsers(users);
        System.out.println("Password changed successfully.");
        return true;
    }

    private boolean verifyPassword(User user, String plainPassword) {
        if (plainPassword == null) {
            return false;
        }
        String hashed = hashPassword(plainPassword);
        return user.getPasswordHash().equals(hashed);
    }
}

