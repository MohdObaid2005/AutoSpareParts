package app;

import java.io.FileInputStream;
import java.io.IOException;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Properties;

public class DBConnection {

    private static final String CONFIG_FILE = "config.properties";

    public static Connection getConnection() throws SQLException, IOException {
        Properties config = new Properties();
        try (FileInputStream file = new FileInputStream(CONFIG_FILE)) {
            config.load(file);
        }

        String url = config.getProperty("db.url");
        String user = config.getProperty("db.user");
        String password = config.getProperty("db.password");

        return DriverManager.getConnection(url, user, password);
    }
}
