package ba.unze.ptf.invotime.util;

import java.io.IOException;
import java.io.InputStream;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Properties;

public final class DatabaseConnection {

    private static DatabaseConnection instance;
    private Connection connection;

    private final String url;
    private final String user;
    private final String password;

    private DatabaseConnection() throws SQLException {
        Properties props = new Properties();
        try (InputStream input = getClass().getClassLoader().getResourceAsStream("db.properties")) {
            if (input == null) {
                throw new SQLException("Konfiguracijski fajl 'db.properties' nije pronađen u src/main/resources.");
            }
            props.load(input);
            this.url = props.getProperty("db.url");
            this.user = props.getProperty("db.user");
            this.password = props.getProperty("db.password", "");

            if (this.url == null || this.url.isBlank() || this.user == null || this.user.isBlank()) {
                throw new SQLException("Nedostaju 'db.url' ili 'db.user' parametri u db.properties.");
            }
        } catch (IOException e) {
            throw new SQLException("Greška prilikom čitanja 'db.properties' fajla: " + e.getMessage(), e);
        }

        this.connection = otvoriNovuKonekciju();
    }

    private Connection otvoriNovuKonekciju() throws SQLException {
        return DriverManager.getConnection(url, user, password);
    }

    public static synchronized DatabaseConnection getInstance() throws SQLException {
        if (instance == null) {
            instance = new DatabaseConnection();
        } else if (instance.connection == null || instance.connection.isClosed()) {
            instance.connection = instance.otvoriNovuKonekciju();
        }
        return instance;
    }

    public Connection getConnection() throws SQLException {
        if (connection == null || connection.isClosed() || !connection.isValid(2)) {
            connection = otvoriNovuKonekciju();
        }
        return connection;
    }

    public static boolean testirajKonekciju() {
        try {
            Connection conn = getInstance().getConnection();
            return conn != null && !conn.isClosed();
        } catch (SQLException e) {
            System.err.println("Konekcija sa MySQL bazom nije uspjela: " + e.getMessage());
            return false;
        }
    }

    public synchronized void zatvoriKonekciju() {
        if (connection != null) {
            try {
                if (!connection.isClosed()) {
                    connection.close();
                }
            } catch (SQLException e) {
                System.err.println("Greška prilikom zatvaranja konekcije: " + e.getMessage());
            }
        }
    }
}