import java.sql.*;

public class Migrator {
    private final Database db;
    public Migrator(Database db) { this.db = db; }

    public void migrate() throws SQLException {
        try (Connection conn = db.connect(); Statement st = conn.createStatement()) {
            st.execute("PRAGMA foreign_keys = ON");
            st.execute("""
                CREATE TABLE IF NOT EXISTS users (
                  id INTEGER PRIMARY KEY,
                  username TEXT NOT NULL UNIQUE
                )
            """);
            
            st.execute("""
                CREATE TABLE IF NOT EXISTS login_events (
                  id INTEGER PRIMARY KEY,
                  user_id INTEGER NOT NULL,
                  ip TEXT NOT NULL,
                  ts TEXT NOT NULL,
                  status TEXT NOT NULL CHECK (status IN ('SUCCESS','FAIL')),
                  FOREIGN KEY(user_id) REFERENCES users(id)
                )
            """);
            
            st.execute("CREATE INDEX IF NOT EXISTS idx_login_user ON login_events(user_id)");
            st.execute("CREATE INDEX IF NOT EXISTS idx_login_ip   ON login_events(ip)");
            st.execute("CREATE INDEX IF NOT EXISTS idx_login_stat ON login_events(status)");
        }
    }
}
