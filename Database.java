import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;

final class Database {
    private static final String DEFAULT_URL =
            "jdbc:mysql://localhost:3306/food_inventory?serverTimezone=UTC";

    private Database() {
    }

    static Connection getConnection() throws SQLException {
        String password = System.getenv("MYSQL_PASSWORD");
        if (password == null) {
            throw new SQLException("Set the MYSQL_PASSWORD environment variable before starting the app.");
        }

        String url = environmentValue("MYSQL_URL", DEFAULT_URL);
        String user = environmentValue("MYSQL_USER", "root");
        return DriverManager.getConnection(url, user, password);
    }

    static void initialize() throws SQLException {
        try (Connection connection = getConnection();
             Statement statement = connection.createStatement()) {
            statement.executeUpdate(
                    "CREATE TABLE IF NOT EXISTS stocks ("
                            + "id INT NOT NULL AUTO_INCREMENT PRIMARY KEY, "
                            + "name VARCHAR(255) NOT NULL, "
                            + "quantity INT NOT NULL, "
                            + "expiry_date DATE NOT NULL)");
            statement.executeUpdate(
                    "CREATE TABLE IF NOT EXISTS institutions ("
                            + "id INT NOT NULL AUTO_INCREMENT PRIMARY KEY, "
                            + "type VARCHAR(20) NOT NULL, "
                            + "name VARCHAR(255) NOT NULL, "
                            + "location VARCHAR(255) NOT NULL)");
        }
    }

    private static String environmentValue(String name, String defaultValue) {
        String value = System.getenv(name);
        return value == null || value.trim().isEmpty() ? defaultValue : value;
    }
}
