import java.util.Map;
import java.util.Scanner;

public class Main {
    private static AuthService authService;
    private static DataService dataService;
    private static Map<String, User> users;
    private static Scanner scanner;
    private static User currentUser;

    public static void main(String[] args) {
        dataService = new DataService();
        users = dataService.loadUsers();
        authService = new AuthService(dataService, users);
        ensureDefaultAdmin();
        scanner = new Scanner(System.in);

        boolean running = true;
        while (running) {
            if (currentUser == null) {
                showMainMenu();
                int choice = getIntInput("Enter your choice: ");
                switch (choice) {
                    case 1:
                        handleSignUp();
                        break;
                    case 2:
                        handleLogin();
                        break;
                    case 3:
                        System.out.println("Exiting...");
                        running = false;
                        break;
                    default:
                        System.out.println("Invalid choice. Please try again.");
                }
            } else {
                if (isSessionExpired(currentUser)) {
                    System.out.println("Session timed out due to inactivity!");
                    currentUser = null;
                    continue;
                }
                if ("ADMIN".equals(currentUser.getRole())) {
                    showAdminDashboard();
                } else {
                    showUserDashboard();
                }
            }
        }
        scanner.close();
    }

    private static void ensureDefaultAdmin() {
        boolean hasAdmin = false;
        for (User user : users.values()) {
            if ("ADMIN".equals(user.getRole())) {
                hasAdmin = true;
                break;
            }
        }
        if (!hasAdmin) {
            String username = "admin";
            String password = "admin123";
            String role = "ADMIN";
            String passwordHash = authService.hashPassword(password);
            User adminUser = new User(username, passwordHash, role);
            users.put(username, adminUser);
            dataService.saveUsers(users);
            System.out.println("Default admin created: admin / admin123");
        }
    }

    private static void showMainMenu() {
        System.out.println("\n=== Secure Login System ===");
        System.out.println("1. Sign Up");
        System.out.println("2. Login");
        System.out.println("3. Exit");
    }

    private static void handleSignUp() {
        System.out.println("\n--- Sign Up ---");
        String username = getStringInput("Enter username: ");
        String password = getStringInput("Enter password: ");
        String role = getStringInput("Enter role (ADMIN/USER): ");

        if (!"ADMIN".equals(role) && !"USER".equals(role)) {
            System.out.println("Invalid role. Role must be ADMIN or USER.");
            return;
        }

        if (authService.signup(username, password, role)) {
            System.out.println("Sign up successful!");
        } else {
            System.out.println("Sign up failed. Username already exists.");
        }
    }

    private static void handleLogin() {
        System.out.println("\n--- Login ---");
        String username = getStringInput("Enter username: ");
        String password = getStringInput("Enter password: ");

        User user = authService.login(username, password);
        if (user != null) {
            currentUser = user;
            System.out.println("Login successful! Welcome, " + user.getUsername() + ".");
        }
    }

    private static void showAdminDashboard() {
        System.out.println("\n=== Admin Dashboard ===");
        System.out.println("1. View my profile");
        System.out.println("2. View all users");
        System.out.println("3. View locked users");
        System.out.println("4. Unlock a user");
        System.out.println("5. Change my password");
        System.out.println("6. Change user role");
        System.out.println("7. Delete a user");
        System.out.println("8. Logout");
        int choice = getIntInput("Enter your choice: ");
        switch (choice) {
            case 1:
                handleViewMyProfile(currentUser);
                refreshSession(currentUser);
                break;
            case 2:
                viewAllUsers();
                refreshSession(currentUser);
                break;
            case 3:
                handleViewLockedUsers();
                refreshSession(currentUser);
                break;
            case 4:
                handleUnlockUser();
                refreshSession(currentUser);
                break;
            case 5:
                handleChangePassword(currentUser);
                refreshSession(currentUser);
                break;
            case 6:
                handleChangeUserRole();
                refreshSession(currentUser);
                break;
            case 7:
                handleDeleteUser(currentUser);
                refreshSession(currentUser);
                break;
            case 8:
                currentUser = null;
                System.out.println("Logged out successfully.");
                break;
            default:
                System.out.println("Invalid choice. Please try again.");
        }
    }

    private static void showUserDashboard() {
        System.out.println("\n=== User Dashboard ===");
        System.out.println("Welcome, " + currentUser.getUsername() + "!");
        System.out.println("1. View my profile");
        System.out.println("2. Change my password");
        System.out.println("3. Logout");
        int choice = getIntInput("Enter your choice: ");
        switch (choice) {
            case 1:
                handleViewMyProfile(currentUser);
                refreshSession(currentUser);
                break;
            case 2:
                handleChangePassword(currentUser);
                refreshSession(currentUser);
                break;
            case 3:
                currentUser = null;
                System.out.println("Logged out successfully.");
                break;
            default:
                System.out.println("Invalid choice. Please try again.");
        }
    }

    private static void viewAllUsers() {
        System.out.println("\n--- All Users ---");
        Map<String, User> users = authService.getAllUsers();
        if (users.isEmpty()) {
            System.out.println("No users found.");
        } else {
            for (User user : users.values()) {
                String status = user.isLocked() ? "LOCKED" : "ACTIVE";
                String lastLogin = user.getLastLogin() == null ? "never" : user.getLastLogin();
                System.out.println(
                        user.getUsername()
                                + " | " + user.getRole()
                                + " | " + status
                                + " | Failed Attempts: " + user.getFailedAttempts()
                                + " | Last Login: " + lastLogin
                                + " | Total Logins: " + user.getTotalLogins()
                );
            }
        }
    }

    private static void handleUnlockUser() {
        System.out.println("\n--- Unlock a User ---");
        Map<String, User> lockedUsers = authService.getLockedUsers();
        if (lockedUsers.isEmpty()) {
            System.out.println("No locked users found.");
            return;
        }
        System.out.println("Locked users:");
        for (User user : lockedUsers.values()) {
            System.out.println("- " + user.getUsername());
        }
        String username = getStringInput("\nEnter username to unlock: ");
        if (authService.unlockAccount(username)) {
            System.out.println("User unlocked successfully");
        } else {
            System.out.println("User not found or not locked");
        }
    }

    private static void handleChangePassword(User user) {
        if (user == null) {
            System.out.println("No user is currently logged in.");
            return;
        }
        System.out.println("\n--- Change Password ---");
        String currentPassword = getStringInput("Enter current password: ");
        String newPassword = getStringInput("Enter new password: ");
        if (currentPassword == null || newPassword == null ||
                currentPassword.trim().isEmpty() || newPassword.trim().isEmpty()) {
            System.out.println("Passwords cannot be empty.");
            return;
        }
        String confirmPassword = getStringInput("Confirm new password: ");
        if (!newPassword.equals(confirmPassword)) {
            System.out.println("Passwords do not match.");
            return;
        }
        if (currentPassword.equals(newPassword)) {
            System.out.println("New password must be different from the current password.");
            return;
        }
        boolean success = authService.changePassword(user.getUsername(), currentPassword, newPassword);
        if (success) {
            System.out.println("Password updated. Please use the new password next time you log in.");
        } else {
            System.out.println("Password change failed.");
        }
    }

    private static void handleDeleteUser(User actor) {
        System.out.println("\n--- Delete a User ---");
        String username = getStringInput("Enter username to delete: ");
        if (username == null || username.trim().isEmpty()) {
            System.out.println("Invalid username.");
            return;
        }
        username = username.trim();
        if (actor != null && username.equals(actor.getUsername())) {
            System.out.println("Cannot delete this user.");
            return;
        }
        if (users.containsKey(username)) {
            users.remove(username);
            dataService.saveUsers(users);
            System.out.println("User deleted successfully.");
        } else {
            System.out.println("Cannot delete this user.");
        }
    }

    private static void handleChangeUserRole() {
        System.out.println("\n--- Change User Role ---");
        viewAllUsers();
        String username = getStringInput("Enter username to change role: ");
        if (username == null || username.trim().isEmpty()) {
            System.out.println("Invalid username.");
            return;
        }
        username = username.trim();
        if (currentUser != null && username.equals(currentUser.getUsername())) {
            System.out.println("Cannot change your own role.");
            return;
        }
        User user = users.get(username);
        if (user == null) {
            System.out.println("User not found.");
            return;
        }
        if ("ADMIN".equals(user.getRole())) {
            user.setRole("USER");
            System.out.println("Role changed to USER for " + username + ".");
        } else {
            user.setRole("ADMIN");
            System.out.println("Role changed to ADMIN for " + username + ".");
        }
        dataService.saveUsers(users);
    }

    private static void handleViewLockedUsers() {
        System.out.println("\n--- Locked Users ---");
        boolean found = false;
        for (User user : users.values()) {
            if (user.isLocked()) {
                found = true;
                System.out.println(user.getUsername() + " | " + user.getRole() + " | Failed Attempts: " + user.getFailedAttempts());
            }
        }
        if (!found) {
            System.out.println("No locked users.");
        }
    }

    private static void handleViewMyProfile(User user) {
        if (user == null) {
            System.out.println("No user is currently logged in.");
            return;
        }
        System.out.println("\n=== My Profile ===");
        System.out.println("Username: " + user.getUsername());
        System.out.println("Role: " + user.getRole());
        System.out.println("Account Status: " + (user.isLocked() ? "LOCKED" : "ACTIVE"));
        System.out.println("Failed Attempts: " + user.getFailedAttempts());
        if (user.getLastLogin() != null) {
            System.out.println("Last Login: " + user.getLastLogin());
        } else {
            System.out.println("Last Login: never");
        }
        System.out.println("Total Logins: " + user.getTotalLogins());
    }

    private static boolean isSessionExpired(User user) {
        if (user == null) {
            return false;
        }
        long lastAction = user.getLastActionTime();
        if (lastAction == 0L) {
            return false;
        }
        long now = System.currentTimeMillis();
        return (now - lastAction) > 30000;
    }

    private static void refreshSession(User user) {
        if (user == null) {
            return;
        }
        user.setLastActionTime(System.currentTimeMillis());
        dataService.saveUsers(users);
    }

    private static String getStringInput(String prompt) {
        System.out.print(prompt);
        return scanner.nextLine();
    }

    private static int getIntInput(String prompt) {
        System.out.print(prompt);
        try {
            int value = Integer.parseInt(scanner.nextLine());
            return value;
        } catch (NumberFormatException e) {
            return -1;
        }
    }
}

