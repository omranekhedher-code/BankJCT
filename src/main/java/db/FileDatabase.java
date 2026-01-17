package db;

import banking.Account;
import banking.Person;
import banking.User;
import operations.Operation;

import java.io.*;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.nio.charset.StandardCharsets;
import java.text.NumberFormat;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import java.time.LocalDateTime; // ✅ NEW

public class FileDatabase {

    // ✅ data dir from system property (default ./data)
    private static final String DATA_DIR = System.getProperty("bankjct.data.dir", "./data");

    private static final String ACCOUNTS_FILE = DATA_DIR + File.separator + "accounts.txt";
    private static final String USERS_FILE = DATA_DIR + File.separator + "users.txt";
    private static final String OPERATIONS_FILE = DATA_DIR + File.separator + "operations.txt";

    // Create files if missing
    static {
        try {
            File dir = new File(DATA_DIR);
            if (!dir.exists()) dir.mkdirs();

            new File(ACCOUNTS_FILE).createNewFile();
            new File(USERS_FILE).createNewFile();
            new File(OPERATIONS_FILE).createNewFile();
        } catch (IOException e) {
            System.out.println("Error creating files: " + e.getMessage());
        }
    }

    // =========================================================
    // ✅ DUPLICATE CHECKS (NEW)
    // =========================================================

    /** Check if username already exists in users.txt (format: id;name;username;password;accountNumber) */
    public static boolean usernameExists(String username) {
        if (username == null) return false;
        String u = username.trim();
        if (u.isEmpty()) return false;

        try (BufferedReader br = new BufferedReader(
                new InputStreamReader(new FileInputStream(USERS_FILE), StandardCharsets.UTF_8))) {

            String line;
            while ((line = br.readLine()) != null) {
                if (line.trim().isEmpty()) continue;

                String[] d = line.split(";");
                // expected: 5 columns
                if (d.length < 3) continue;

                String fileUsername = d[2];
                if (u.equals(fileUsername)) return true;
            }
        } catch (IOException e) {
            System.out.println("Error checking username: " + e.getMessage());
        }
        return false;
    }

    /** Check if accountNumber already exists in accounts.txt (format: accountNumber;balance) */
    public static boolean accountExists(int accountNumber) {
        if (accountNumber <= 0) return false;

        try (BufferedReader br = new BufferedReader(
                new InputStreamReader(new FileInputStream(ACCOUNTS_FILE), StandardCharsets.UTF_8))) {

            String line;
            while ((line = br.readLine()) != null) {
                if (line.trim().isEmpty()) continue;

                String[] d = line.split(";");
                if (d.length < 1) continue;

                try {
                    int num = Integer.parseInt(d[0].trim());
                    if (num == accountNumber) return true;
                } catch (NumberFormatException ignored) {
                    // skip corrupted lines
                }
            }
        } catch (IOException e) {
            System.out.println("Error checking account number: " + e.getMessage());
        }
        return false;
    }

    // ===================== SAVE ACCOUNT ======================
    public static void saveAccount(Account acc) {
        try {
            if (accountExists(acc.getAccountNumber())) return;

            try (BufferedWriter bw = new BufferedWriter(new FileWriter(ACCOUNTS_FILE, true))) {
                bw.write(acc.getAccountNumber() + ";" + acc.getBalance());
                bw.newLine();
            }
        } catch (IOException e) {
            System.out.println("Error saving account: " + e.getMessage());
        }
    }

    public static void saveAccount(int accountNumber, double balance) {
        try {
            // ✅ prevent duplicates
            if (accountExists(accountNumber)) return;

            try (BufferedWriter bw = new BufferedWriter(
                    new OutputStreamWriter(new FileOutputStream(ACCOUNTS_FILE, true), StandardCharsets.UTF_8))) {

                bw.write(accountNumber + ";" + balance);
                bw.newLine();
            }
        } catch (Exception e) {
            System.out.println("Error saving account: " + e.getMessage());
        }
    }

    // ===================== SAVE USER ======================
    public static void saveUser(User user) {
        try (BufferedWriter bw = new BufferedWriter(new FileWriter(USERS_FILE, true))) {
            bw.write(user.getId() + ";" + user.getName() + ";" +
                    user.getUsername() + ";" + user.getPassword() + ";" +
                    user.getAccount().getAccountNumber());
            bw.newLine();
        } catch (IOException e) {
            System.out.println("Error saving user: " + e.getMessage());
        }
    }

    // ===================== SAVE OPERATION ======================
    // ✅ kept for compatibility (writes: id;type;amount;date;accountNumber)
    public static void saveOperation(Operation op) {
        try (BufferedWriter bw = new BufferedWriter(
                new OutputStreamWriter(new FileOutputStream(OPERATIONS_FILE, true), StandardCharsets.UTF_8))) {
            bw.write(op.getId() + ";" + op.getType() + ";" + op.getAmount() + ";" +
                    op.getDate().toString() + ";" + op.getAccountNumber());
            bw.newLine();
        } catch (IOException e) {
            System.out.println("Error saving operation: " + e.getMessage());
        }
    }

    // =========================================================
    // ✅ OPERATIONS HELPERS (NEW) for Admin deposit/withdraw
    // format required: opId;TYPE;amount;timestamp;accountNumber
    // =========================================================

    /** Returns next operation id (max existing id + 1). */
    public static synchronized int nextOperationId() {
        int max = 0;
        try (BufferedReader br = new BufferedReader(
                new InputStreamReader(new FileInputStream(OPERATIONS_FILE), StandardCharsets.UTF_8))) {

            String line;
            while ((line = br.readLine()) != null) {
                line = line.trim();
                if (line.isEmpty()) continue;

                String[] d = line.split(";");
                if (d.length < 1) continue;

                try {
                    int id = Integer.parseInt(d[0].trim());
                    if (id > max) max = id;
                } catch (NumberFormatException ignored) {
                    // skip corrupted lines
                }
            }
        } catch (FileNotFoundException e) {
            return 1; // if file missing
        } catch (Exception e) {
            System.out.println("Error reading operations for next id: " + e.getMessage());
        }
        return max + 1;
    }

    /** Append operation line in operations.txt using the required format. */
    public static synchronized void appendOperation(int opId, String type, double amount, LocalDateTime ts, int accountNumber) {
        try (BufferedWriter bw = new BufferedWriter(
                new OutputStreamWriter(new FileOutputStream(OPERATIONS_FILE, true), StandardCharsets.UTF_8))) {

            // ✅ EXACT FORMAT: opId;TYPE;amount;timestamp;accountNumber
            bw.write(opId + ";" + type + ";" + amount + ";" + ts + ";" + accountNumber);
            bw.newLine();
            bw.flush();
        } catch (Exception e) {
            System.out.println("Error appending operation: " + e.getMessage());
        }
    }

    public static void rewriteUsers(List<Person> users) {
        try (BufferedWriter bw = new BufferedWriter(new FileWriter(USERS_FILE, false))) {
            for (Person p : users) {
                if (p instanceof User u) {
                    bw.write(u.getId() + ";" + u.getName() + ";" + u.getUsername() +
                            ";" + u.getPassword() + ";" + u.getAccount().getAccountNumber());
                    bw.newLine();
                }
            }
        } catch (Exception e) {
            System.out.println("Error rewriting users: " + e.getMessage());
        }
    }

    // ===================== REWRITE ACCOUNTS ======================
    public static void rewriteAccounts(HashMap<Integer, Account> accounts) {
        try (BufferedWriter bw = new BufferedWriter(new FileWriter(ACCOUNTS_FILE))) {
            for (Account acc : accounts.values()) {
                bw.write(acc.getAccountNumber() + ";" + acc.getBalance());
                bw.newLine();
            }
        } catch (Exception e) {
            System.out.println("Error rewriting accounts: " + e.getMessage());
        }
    }

    // ===================== LOAD ACCOUNTS ======================
    public static void loadAccounts(HashMap<Integer, Account> accounts) {
        try (BufferedReader br = new BufferedReader(new FileReader(ACCOUNTS_FILE))) {
            String line;
            while ((line = br.readLine()) != null) {
                if (line.trim().isEmpty()) continue;

                String[] data = line.split(";");
                int num = Integer.parseInt(data[0]);
                double bal = Double.parseDouble(data[1]);

                accounts.put(num, new Account(num, bal));
            }
        } catch (Exception e) {
            System.out.println("Error loading accounts: " + e.getMessage());
        }
    }

    // ===================== LOAD USERS ======================
    public static void loadUsers(List<Person> users, HashMap<Integer, Account> accounts) {
        try (BufferedReader br = new BufferedReader(new FileReader(USERS_FILE))) {
            String line;
            while ((line = br.readLine()) != null) {
                if (line.trim().isEmpty()) continue;

                String[] d = line.split(";");
                int id = Integer.parseInt(d[0]);
                String name = d[1];
                String username = d[2];
                String password = d[3];
                int accNum = Integer.parseInt(d[4]);

                Account acc = accounts.get(accNum);
                users.add(new User(id, name, username, password, acc));
            }
        } catch (Exception e) {
            System.out.println("Error loading users: " + e.getMessage());
        }
    }

    // ===================== LOAD OPERATIONS ======================
    public static void loadOperations(HashMap<Integer, Account> accounts) {
        try (BufferedReader br = new BufferedReader(new FileReader(OPERATIONS_FILE))) {
            String line;
            while ((line = br.readLine()) != null) {
                if (line.trim().isEmpty()) continue;

                String[] d = line.split(";");
                int id = Integer.parseInt(d[0]);
                String type = d[1];
                double amount = Double.parseDouble(d[2]);
                String date = d[3];
                int accountNum = Integer.parseInt(d[4]);

                Account acc = accounts.get(accountNum);
                if (acc != null) {
                    acc.loadOperationFromFile(id, type, amount, date);
                }
            }
        } catch (Exception e) {
            System.out.println("Error loading operations: " + e.getMessage());
        }
    }

    // =========================================================
    // ✅ NEW: Load operations for a specific account
    // for dashboard_user.html endpoint /api/user/operations
    // reads operations.txt lines:
    //   id;TYPE;amount;2026-01-17T16:10:51.054606900;accountNumber
    // =========================================================
    public static List<java.util.Map<String, Object>> loadOperationsForAccount(int accountNumber) {
        List<java.util.Map<String, Object>> list = new ArrayList<>();
        if (accountNumber <= 0) return list;

        try (BufferedReader br = new BufferedReader(
                new InputStreamReader(new FileInputStream(OPERATIONS_FILE), StandardCharsets.UTF_8))) {

            String line;
            while ((line = br.readLine()) != null) {
                line = line.trim();
                if (line.isEmpty()) continue;

                String[] d = line.split(";");
                if (d.length < 5) continue;

                int id;
                double amount;
                int acc;
                try {
                    id = Integer.parseInt(d[0].trim());
                    amount = Double.parseDouble(d[2].trim());
                    acc = Integer.parseInt(d[4].trim());
                } catch (NumberFormatException ex) {
                    continue; // skip corrupted line
                }

                if (acc != accountNumber) continue;

                String type = d[1].trim();
                String date = d[3].trim(); // keep as String (frontend formats it)

                list.add(java.util.Map.of(
                        "id", id,
                        "type", type,
                        "amount", amount,
                        "date", date,
                        "accountNumber", acc,
                        "currency", "TND"
                ));
            }
        } catch (Exception e) {
            System.out.println("Error loading operations for account: " + e.getMessage());
        }

        // latest first
        list.sort((a, b) -> Integer.compare((int) b.get("id"), (int) a.get("id")));
        return list;
    }

    public static void updateUserCredentials(User updatedUser) {
        try {
            List<String> allUsers = new ArrayList<>();

            try (BufferedReader br = new BufferedReader(new FileReader(USERS_FILE))) {
                String line;
                while ((line = br.readLine()) != null) {
                    String[] d = line.split(";");
                    int id = Integer.parseInt(d[0]);

                    if (id != updatedUser.getId()) {
                        allUsers.add(line);
                    } else {
                        allUsers.add(
                                updatedUser.getId() + ";" +
                                        updatedUser.getName() + ";" +
                                        updatedUser.getUsername() + ";" +
                                        updatedUser.getPassword() + ";" +
                                        updatedUser.getAccount().getAccountNumber()
                        );
                    }
                }
            }

            try (BufferedWriter bw = new BufferedWriter(new FileWriter(USERS_FILE))) {
                for (String u : allUsers) {
                    bw.write(u);
                    bw.newLine();
                }
            }

        } catch (Exception e) {
            System.out.println("Error updating user credentials: " + e.getMessage());
        }
    }

    public static final class ClientBalanceResult {
        private final String clientId;
        private final String rawValue;
        private final double numericValue;
        private final int lineNumber;
        private final String formatted;

        public ClientBalanceResult(String clientId, String rawValue, double numericValue, int lineNumber, String formatted) {
            this.clientId = clientId;
            this.rawValue = rawValue;
            this.numericValue = numericValue;
            this.lineNumber = lineNumber;
            this.formatted = formatted;
        }

        public String getClientId() { return clientId; }
        public String getRawValue() { return rawValue; }
        public double getNumericValue() { return numericValue; }
        public int getLineNumber() { return lineNumber; }
        public String getFormatted() { return formatted; }
    }

    public static ClientBalanceResult getClientBalance(String clientId) {
        Pattern pattern = Pattern.compile("^([^;]+);(.*)$");
        int lineNumber = 0;
        int matches = 0;
        boolean hasData = false;
        String firstRaw = null;
        int firstLine = -1;

        try (BufferedReader br = new BufferedReader(
                new InputStreamReader(new FileInputStream(ACCOUNTS_FILE), StandardCharsets.UTF_8))) {
            String line;
            while ((line = br.readLine()) != null) {
                lineNumber++;
                if (line.trim().isEmpty()) continue;
                hasData = true;

                Matcher m = pattern.matcher(line);
                if (!m.matches()) continue;

                String id = m.group(1);
                if (id.equals(clientId)) {
                    matches++;
                    if (matches == 1) {
                        firstRaw = m.group(2).trim();
                        firstLine = lineNumber;
                    } else {
                        break;
                    }
                }
            }
        } catch (IOException e) {
            throw new IllegalStateException("Error: Unable to access accounts file (reason: " + e.getMessage() + ")");
        }

        if (!hasData) throw new IllegalStateException("Error: Accounts file is empty or corrupted");
        if (matches == 0) throw new IllegalArgumentException("Warning: No records found for client ID " + clientId);
        if (matches > 1) throw new IllegalStateException("Error: Multiple records found for client ID " + clientId);
        if (firstRaw == null) throw new IllegalStateException("Error: Invalid record for client ID " + clientId);

        double value;
        try {
            value = parseBalanceValue(firstRaw);
        } catch (IllegalArgumentException ex) {
            throw new IllegalArgumentException("Error: Invalid balance format '" + firstRaw + "' at line " + firstLine);
        }

        String formatted = formatBalance(clientId, value);
        return new ClientBalanceResult(clientId, firstRaw, value, firstLine, formatted);
    }

    static double parseBalanceValue(String raw) {
        if (raw == null) throw new IllegalArgumentException("Null balance");
        String cleaned = raw.trim();
        if (cleaned.isEmpty()) throw new IllegalArgumentException("Empty balance");

        cleaned = cleaned.replaceAll("\\p{Sc}", "");
        cleaned = cleaned.replace(" ", "");

        int lastDot = cleaned.lastIndexOf('.');
        int lastComma = cleaned.lastIndexOf(',');
        char decimalSeparator = 0;
        if (lastDot >= 0 && lastComma >= 0) {
            decimalSeparator = lastDot > lastComma ? '.' : ',';
        } else if (lastDot >= 0) {
            decimalSeparator = '.';
        } else if (lastComma >= 0) {
            decimalSeparator = ',';
        }

        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < cleaned.length(); i++) {
            char c = cleaned.charAt(i);
            if (Character.isDigit(c) || c == '+' || c == '-') {
                sb.append(c);
            } else if (c == '.' || c == ',') {
                if (decimalSeparator != 0 && c == decimalSeparator) {
                    sb.append('.');
                }
            } else {
                throw new IllegalArgumentException("Non-numeric character");
            }
        }

        String normalized = sb.toString();
        if (!normalized.matches("[+-]?\\d+(\\.\\d+)?")) {
            throw new IllegalArgumentException("Invalid numeric format");
        }

        double value = Double.parseDouble(normalized);
        if (Double.isNaN(value) || Double.isInfinite(value)) {
            throw new IllegalArgumentException("Invalid numeric value");
        }
        return value;
    }

    // ✅✅✅ CHANGED HERE: return NUMBER ONLY (no sentence)
    private static String formatBalance(String clientId, double value) {
        NumberFormat nf = NumberFormat.getNumberInstance(Locale.US);
        nf.setMinimumFractionDigits(2);
        nf.setMaximumFractionDigits(2);
        return nf.format(value); // مثال: 1,250.00
    }

    // =========================================================
    // ✅ DELETE HELPERS (NEW) for Admin delete account
    // =========================================================

    /** Delete account line from accounts.txt (format: accountNumber;balance). Returns true if removed. */
    public static synchronized boolean deleteAccountByNumber(int accountNumber) {
        if (accountNumber <= 0) return false;

        List<String> kept = new ArrayList<>();
        boolean removed = false;

        try (BufferedReader br = new BufferedReader(
                new InputStreamReader(new FileInputStream(ACCOUNTS_FILE), StandardCharsets.UTF_8))) {

            String line;
            while ((line = br.readLine()) != null) {
                String s = line.trim();
                if (s.isEmpty()) continue;

                String[] d = s.split(";");
                if (d.length < 1) {
                    kept.add(line);
                    continue;
                }

                try {
                    int num = Integer.parseInt(d[0].trim());
                    if (num == accountNumber) {
                        removed = true;
                        continue; // skip this line (delete)
                    }
                } catch (NumberFormatException ignored) {
                    // keep corrupted line
                }

                kept.add(line);
            }
        } catch (Exception e) {
            System.out.println("Error deleting account: " + e.getMessage());
            return false;
        }

        try (BufferedWriter bw = new BufferedWriter(
                new OutputStreamWriter(new FileOutputStream(ACCOUNTS_FILE, false), StandardCharsets.UTF_8))) {
            for (String l : kept) {
                bw.write(l);
                bw.newLine();
            }
        } catch (Exception e) {
            System.out.println("Error rewriting accounts after delete: " + e.getMessage());
            return false;
        }

        return removed;
    }

    /**
     * Delete all operations for accountNumber from operations.txt.
     * Expected format: opId;TYPE;amount;timestamp;accountNumber
     * Returns number of deleted operations.
     */
    public static synchronized int deleteOperationsByAccountNumber(int accountNumber) {
        if (accountNumber <= 0) return 0;

        List<String> kept = new ArrayList<>();
        int removed = 0;

        try (BufferedReader br = new BufferedReader(
                new InputStreamReader(new FileInputStream(OPERATIONS_FILE), StandardCharsets.UTF_8))) {

            String line;
            while ((line = br.readLine()) != null) {
                String s = line.trim();
                if (s.isEmpty()) continue;

                String[] d = s.split(";");
                boolean match = false;

                // accountNumber is last column (index 4) in your format
                if (d.length >= 5) {
                    try {
                        int acc = Integer.parseInt(d[4].trim());
                        if (acc == accountNumber) match = true;
                    } catch (NumberFormatException ignored) {}
                }

                if (match) {
                    removed++;
                } else {
                    kept.add(line);
                }
            }
        } catch (Exception e) {
            System.out.println("Error deleting operations: " + e.getMessage());
            return 0;
        }

        try (BufferedWriter bw = new BufferedWriter(
                new OutputStreamWriter(new FileOutputStream(OPERATIONS_FILE, false), StandardCharsets.UTF_8))) {
            for (String l : kept) {
                bw.write(l);
                bw.newLine();
            }
        } catch (Exception e) {
            System.out.println("Error rewriting operations after delete: " + e.getMessage());
            return 0;
        }

        return removed;
    }

    /** Delete user line from users.txt by accountNumber (format: id;name;username;password;accountNumber). Returns true if removed. */
    public static synchronized boolean deleteUserByAccountNumber(int accountNumber) {
        if (accountNumber <= 0) return false;

        List<String> kept = new ArrayList<>();
        boolean removed = false;

        try (BufferedReader br = new BufferedReader(
                new InputStreamReader(new FileInputStream(USERS_FILE), StandardCharsets.UTF_8))) {

            String line;
            while ((line = br.readLine()) != null) {
                String s = line.trim();
                if (s.isEmpty()) continue;

                String[] d = s.split(";");
                if (d.length < 5) {
                    kept.add(line);
                    continue;
                }

                try {
                    int acc = Integer.parseInt(d[4].trim());
                    if (acc == accountNumber) {
                        removed = true;
                        continue; // delete
                    }
                } catch (NumberFormatException ignored) {
                    // keep corrupted line
                }

                kept.add(line);
            }
        } catch (Exception e) {
            System.out.println("Error deleting user by accountNumber: " + e.getMessage());
            return false;
        }

        try (BufferedWriter bw = new BufferedWriter(
                new OutputStreamWriter(new FileOutputStream(USERS_FILE, false), StandardCharsets.UTF_8))) {
            for (String l : kept) {
                bw.write(l);
                bw.newLine();
            }
        } catch (Exception e) {
            System.out.println("Error rewriting users after delete: " + e.getMessage());
            return false;
        }

        return removed;
    }

    // =========================================================
    // ✅ DELETE OPERATION (NEW) from operations.txt by opId
    // format: opId;TYPE;amount;timestamp;accountNumber
    // =========================================================

    /** Delete one operation by opId from operations.txt. Returns true if removed. */
    public static synchronized boolean deleteOperationById(int opId) {
        if (opId <= 0) return false;

        List<String> kept = new ArrayList<>();
        boolean removed = false;

        try (BufferedReader br = new BufferedReader(
                new InputStreamReader(new FileInputStream(OPERATIONS_FILE), StandardCharsets.UTF_8))) {

            String line;
            while ((line = br.readLine()) != null) {
                String s = line.trim();
                if (s.isEmpty()) continue;

                String[] d = s.split(";");
                if (d.length < 1) {
                    kept.add(line);
                    continue;
                }

                try {
                    int id = Integer.parseInt(d[0].trim());
                    if (id == opId) {
                        removed = true;
                        continue; // delete this line
                    }
                } catch (NumberFormatException ignored) {
                    // keep corrupted line
                }

                kept.add(line);
            }

        } catch (Exception e) {
            System.out.println("Error deleting operation by id: " + e.getMessage());
            return false;
        }

        try (BufferedWriter bw = new BufferedWriter(
                new OutputStreamWriter(new FileOutputStream(OPERATIONS_FILE, false), StandardCharsets.UTF_8))) {
            for (String l : kept) {
                bw.write(l);
                bw.newLine();
            }
        } catch (Exception e) {
            System.out.println("Error rewriting operations after delete by id: " + e.getMessage());
            return false;
        }

        return removed;
    }
}
