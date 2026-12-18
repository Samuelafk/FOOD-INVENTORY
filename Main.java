import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Scanner;

public class Main {
    private static final int REMINDER_WINDOW_DAYS = 7;

    private final Scanner scanner = new Scanner(System.in);
    private final Inventory inventory = new Inventory();
    private final InstitutionDirectory institutions = new InstitutionDirectory();

    public static void main(String[] args) {
        try {
            new Main().run();
        } catch (SQLException exception) {
            System.err.println("Could not access the MySQL database: " + exception.getMessage());
            System.exit(1);
        }
    }

    private void run() throws SQLException {
        Database.initialize();
        System.out.println("Food Inventory and Nearby Institutions");
        showExpiryReminders();

        boolean running = true;
        while (running) {
            printMenu();
            Integer choice = readInteger("Choose an option: ");
            if (choice == null) {
                break;
            }

            switch (choice) {
                case 1:
                    addStock();
                    break;
                case 2:
                    removeStock();
                    break;
                case 3:
                    showStocks();
                    break;
                case 4:
                    showExpiryReminders();
                    break;
                case 5:
                    addInstitution();
                    break;
                case 6:
                    removeInstitution();
                    break;
                case 7:
                    showInstitutions();
                    break;
                case 0:
                    running = false;
                    break;
                default:
                    System.out.println("Please choose an option from 0 to 7.");
            }
        }

        System.out.println("Goodbye. See you next time!");
    }

    private void printMenu() {
        System.out.println();
        System.out.println("1. Add stock");
        System.out.println("2. Remove stock");
        System.out.println("3. Show stocks and expiry dates");
        System.out.println("4. Show expiry reminders");
        System.out.println("5. Add nearby school/college");
        System.out.println("6. Delete nearby school/college");
        System.out.println("7. Show nearby schools/colleges");
        System.out.println("0. Exit");
    }

    private void addStock() throws SQLException {
        String name = readRequiredText("Stock name: ");
        Integer quantity = readPositiveInteger("Quantity: ");
        if (quantity == null) {
            return;
        }
        LocalDate expiryDate = readDate("Expiry date (YYYY-MM-DD): ");
        if (expiryDate == null) {
            return;
        }

        Stock stock = inventory.add(name, quantity, expiryDate);
        System.out.println("Added stock #" + stock.id + ".");
        showExpiryReminders();
    }

    private void removeStock() throws SQLException {
        Integer id = readPositiveInteger("Stock ID to remove: ");
        if (id == null) {
            return;
        }

        if (inventory.remove(id)) {
            System.out.println("Removed stock #" + id + ".");
        } else {
            System.out.println("No stock found with ID " + id + ".");
        }
    }

    private void showStocks() throws SQLException {
        List<Stock> stocks = inventory.getAllSortedByExpiry();
        if (stocks.isEmpty()) {
            System.out.println("No stocks have been added.");
            return;
        }

        System.out.printf("%-5s %-24s %-10s %-12s %-12s%n",
                "ID", "Name", "Quantity", "Expiry", "Status");
        for (Stock stock : stocks) {
            System.out.printf("%-5d %-24s %-10d %-12s %-12s%n",
                    stock.id, stock.name, stock.quantity, stock.expiryDate,
                    getExpiryStatus(stock.expiryDate));
        }
    }

    private void showExpiryReminders() throws SQLException {
        LocalDate today = LocalDate.now();
        LocalDate reminderDate = today.plusDays(REMINDER_WINDOW_DAYS);
        List<Stock> dueStocks = inventory.getExpiringBy(reminderDate);

        System.out.println();
        System.out.println("Expiry reminders (next " + REMINDER_WINDOW_DAYS + " days)");
        if (dueStocks.isEmpty()) {
            System.out.println("No stocks are expired or expiring within the reminder window.");
            return;
        }

        for (Stock stock : dueStocks) {
            long days = ChronoUnit.DAYS.between(today, stock.expiryDate);
            String timing;
            if (days < 0) {
                timing = "EXPIRED " + Math.abs(days) + " day(s) ago";
            } else if (days == 0) {
                timing = "EXPIRES TODAY";
            } else {
                timing = "EXPIRES IN " + days + " day(s)";
            }
            System.out.printf("#%d %s (quantity %d) - %s, expiry %s%n",
                    stock.id, stock.name, stock.quantity, timing, stock.expiryDate);
        }
    }

    private void addInstitution() throws SQLException {
        System.out.println("1. School");
        System.out.println("2. College");
        Integer typeChoice = readInteger("Institution type: ");
        if (typeChoice == null) {
            return;
        }
        if (typeChoice != 1 && typeChoice != 2) {
            System.out.println("Please choose 1 for school or 2 for college.");
            return;
        }

        String type = typeChoice == 1 ? "School" : "College";
        String name = readRequiredText(type + " name: ");
        String location = readRequiredText("Area/location: ");
        Institution institution = institutions.add(type, name, location);
        System.out.println("Added " + type.toLowerCase() + " #" + institution.id + ".");
    }

    private void removeInstitution() throws SQLException {
        Integer id = readPositiveInteger("School/college ID to delete: ");
        if (id == null) {
            return;
        }

        if (institutions.remove(id)) {
            System.out.println("Deleted institution #" + id + ".");
        } else {
            System.out.println("No school or college found with ID " + id + ".");
        }
    }

    private void showInstitutions() throws SQLException {
        List<Institution> entries = institutions.getAll();
        if (entries.isEmpty()) {
            System.out.println("No nearby schools or colleges have been added.");
            return;
        }

        System.out.printf("%-5s %-10s %-30s %-30s%n", "ID", "Type", "Name", "Area/location");
        for (Institution institution : entries) {
            System.out.printf("%-5d %-10s %-30s %-30s%n",
                    institution.id, institution.type, institution.name, institution.location);
        }
    }

    private String getExpiryStatus(LocalDate expiryDate) {
        LocalDate today = LocalDate.now();
        if (expiryDate.isBefore(today)) {
            return "Expired";
        }
        if (!expiryDate.isAfter(today.plusDays(REMINDER_WINDOW_DAYS))) {
            return "Expiring soon";
        }
        return "Good";
    }

    private String readRequiredText(String prompt) {
        while (true) {
            System.out.print(prompt);
            String value = scanner.nextLine().trim();
            if (!value.isEmpty()) {
                return value;
            }
            System.out.println("This value cannot be empty.");
        }
    }

    private Integer readInteger(String prompt) {
        System.out.print(prompt);
        String input = scanner.nextLine().trim();
        try {
            return Integer.valueOf(input);
        } catch (NumberFormatException exception) {
            System.out.println("Enter a whole number.");
            return null;
        }
    }

    private Integer readPositiveInteger(String prompt) {
        while (true) {
            Integer value = readInteger(prompt);
            if (value == null) {
                return null;
            }
            if (value > 0) {
                return value;
            }
            System.out.println("Enter a number greater than zero.");
        }
    }

    private LocalDate readDate(String prompt) {
        while (true) {
            System.out.print(prompt);
            try {
                return LocalDate.parse(scanner.nextLine().trim());
            } catch (DateTimeParseException exception) {
                System.out.println("Use a valid date in YYYY-MM-DD format.");
            }
        }
    }

    private static final class Stock {
        private final int id;
        private final String name;
        private final int quantity;
        private final LocalDate expiryDate;

        private Stock(int id, String name, int quantity, LocalDate expiryDate) {
            this.id = id;
            this.name = name;
            this.quantity = quantity;
            this.expiryDate = expiryDate;
        }
    }

    private static final class Inventory {
        private Stock add(String name, int quantity, LocalDate expiryDate) throws SQLException {
            String sql = "INSERT INTO stocks (name, quantity, expiry_date) VALUES (?, ?, ?)";
            try (Connection connection = Database.getConnection();
                 PreparedStatement statement = connection.prepareStatement(
                         sql, Statement.RETURN_GENERATED_KEYS)) {
                statement.setString(1, name);
                statement.setInt(2, quantity);
                statement.setDate(3, java.sql.Date.valueOf(expiryDate));
                statement.executeUpdate();
                try (ResultSet keys = statement.getGeneratedKeys()) {
                    if (!keys.next()) {
                        throw new SQLException("MySQL did not return an ID for the new stock.");
                    }
                    return new Stock(keys.getInt(1), name, quantity, expiryDate);
                }
            }
        }

        private boolean remove(int id) throws SQLException {
            try (Connection connection = Database.getConnection();
                 PreparedStatement statement = connection.prepareStatement(
                         "DELETE FROM stocks WHERE id = ?")) {
                statement.setInt(1, id);
                return statement.executeUpdate() > 0;
            }
        }

        private List<Stock> getAllSortedByExpiry() throws SQLException {
            List<Stock> result = new ArrayList<>();
            String sql = "SELECT id, name, quantity, expiry_date FROM stocks "
                    + "ORDER BY expiry_date, id";
            try (Connection connection = Database.getConnection();
                 PreparedStatement statement = connection.prepareStatement(sql);
                 ResultSet rows = statement.executeQuery()) {
                while (rows.next()) {
                    result.add(new Stock(
                            rows.getInt("id"),
                            rows.getString("name"),
                            rows.getInt("quantity"),
                            rows.getDate("expiry_date").toLocalDate()));
                }
            }
            return result;
        }

        private List<Stock> getExpiringBy(LocalDate deadline) throws SQLException {
            List<Stock> result = new ArrayList<>();
            String sql = "SELECT id, name, quantity, expiry_date FROM stocks "
                    + "WHERE expiry_date <= ? ORDER BY expiry_date, id";
            try (Connection connection = Database.getConnection();
                 PreparedStatement statement = connection.prepareStatement(sql)) {
                statement.setDate(1, java.sql.Date.valueOf(deadline));
                try (ResultSet rows = statement.executeQuery()) {
                    while (rows.next()) {
                        result.add(new Stock(
                                rows.getInt("id"),
                                rows.getString("name"),
                                rows.getInt("quantity"),
                                rows.getDate("expiry_date").toLocalDate()));
                    }
                }
            }
            return result;
        }
    }

    private static final class Institution {
        private final int id;
        private final String type;
        private final String name;
        private final String location;

        private Institution(int id, String type, String name, String location) {
            this.id = id;
            this.type = type;
            this.name = name;
            this.location = location;
        }
    }

    private static final class InstitutionDirectory {
        private Institution add(String type, String name, String location) throws SQLException {
            String sql = "INSERT INTO institutions (type, name, location) VALUES (?, ?, ?)";
            try (Connection connection = Database.getConnection();
                 PreparedStatement statement = connection.prepareStatement(
                         sql, Statement.RETURN_GENERATED_KEYS)) {
                statement.setString(1, type);
                statement.setString(2, name);
                statement.setString(3, location);
                statement.executeUpdate();
                try (ResultSet keys = statement.getGeneratedKeys()) {
                    if (!keys.next()) {
                        throw new SQLException("MySQL did not return an ID for the new institution.");
                    }
                    return new Institution(keys.getInt(1), type, name, location);
                }
            }
        }

        private boolean remove(int id) throws SQLException {
            try (Connection connection = Database.getConnection();
                 PreparedStatement statement = connection.prepareStatement(
                         "DELETE FROM institutions WHERE id = ?")) {
                statement.setInt(1, id);
                return statement.executeUpdate() > 0;
            }
        }

        private List<Institution> getAll() throws SQLException {
            List<Institution> result = new ArrayList<>();
            String sql = "SELECT id, type, name, location FROM institutions ORDER BY id";
            try (Connection connection = Database.getConnection();
                 PreparedStatement statement = connection.prepareStatement(sql);
                 ResultSet rows = statement.executeQuery()) {
                while (rows.next()) {
                    result.add(new Institution(
                            rows.getInt("id"),
                            rows.getString("type"),
                            rows.getString("name"),
                            rows.getString("location")));
                }
            }
            return result;
        }
    }
}