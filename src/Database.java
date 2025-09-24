import java.sql.*;

public class Database {
    private final String url;
    public Database(String file) { this.url = "jdbc:sqlite:" + file; }
    public Connection connect() throws SQLException { return DriverManager.getConnection(url); }
}
