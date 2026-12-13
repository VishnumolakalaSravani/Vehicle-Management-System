import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

public class DBConnection {

    private static final String URL =
        "jdbc:oracle:thin:@localhost:1521/XEPDB1";

    private static final String USER =
        System.getenv("ORACLE_DB_USER");

    private static final String PASSWORD =
        System.getenv("ORACLE_DB_PASSWORD");

    public static Connection getConnection() throws SQLException {

        if (USER == null || USER.isBlank()
                || PASSWORD == null || PASSWORD.isBlank()) {
            throw new SQLException(
                "Database credentials are not configured."
            );
        }

        return DriverManager.getConnection(URL, USER, PASSWORD);
    }
}
