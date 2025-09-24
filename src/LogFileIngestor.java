import java.io.*;
import java.nio.file.*;
import java.sql.*;

/*
Reads a text log and inserts into SQLite.
Log format:
2025-09-10T13:11:55 alice   10.0.0.5 FAIL
2025-09-10T02:14:03 bob    50.34.10.8 SUCCESS
 */
public class LogFileIngestor {
    private final Database db;

    public LogFileIngestor(Database db) { this.db = db; }

    //If the file doesn't exist, create it with sample data. */
    public void ensureSampleLog(String path) throws IOException {
        Path p = Paths.get(path);
        if (Files.exists(p)) return;
        Files.createDirectories(p.getParent() == null ? Paths.get(".") : p.getParent());
        try (PrintWriter pw = new PrintWriter(Files.newBufferedWriter(p))) {
            pw.println("2025-09-10T13:11:55 alice 10.0.0.5 FAIL");
            pw.println("2025-09-10T13:12:10 alice 10.0.0.5 FAIL");
            pw.println("2025-09-10T13:12:20 alice 10.0.0.5 FAIL");
            pw.println("2025-09-10T13:12:30 alice 10.0.0.5 FAIL");
            pw.println("2025-09-10T02:14:03 bob   50.34.10.8 SUCCESS");
            pw.println("2025-09-10T03:01:02 bob   50.34.10.8 FAIL");
            pw.println("2025-09-10T03:02:07 bob   50.34.10.8 FAIL");
            pw.println("2025-09-10T03:03:15 charlie 50.34.10.8 FAIL");
            pw.println("2025-09-10T03:03:55 charlie 50.34.10.8 FAIL");
            pw.println("2025-09-10T03:04:01 charlie 50.34.10.8 FAIL");
        }
    }

    //Parse the file and insert rows.
    public void ingest(String path) throws Exception {
        try (BufferedReader br = Files.newBufferedReader(Paths.get(path));
             Connection conn = db.connect()) {
            conn.setAutoCommit(false);

            try (PreparedStatement upsertUser = conn.prepareStatement(
                     "INSERT INTO users(username) VALUES (?) ON CONFLICT(username) DO NOTHING");
                 PreparedStatement selectUserId = conn.prepareStatement(
                     "SELECT id FROM users WHERE username=?");
                 PreparedStatement insertEvent = conn.prepareStatement(
                     "INSERT OR IGNORE INTO login_events(user_id, ip, ts, status) VALUES (?,?,?,?)");
            ) {
                String line;
                while ((line = br.readLine()) != null) {
                    line = line.trim();
                    if (line.isEmpty() || line.startsWith("#")) continue;

                    // Expect 4 tokens: ts, username, ip, status
                    String[] parts = line.split("\\s+");
                    if (parts.length != 4) continue;

                    String ts = parts[0], user = parts[1], ip = parts[2], status = parts[3];
                    if (!(status.equals("SUCCESS") || status.equals("FAIL"))) continue;

                    // Ensure user exists
                    upsertUser.setString(1, user);
                    upsertUser.executeUpdate();

                    // Look up user's id
                    int userId = -1;
                    selectUserId.setString(1, user);
                    try (ResultSet rs = selectUserId.executeQuery()) {
                        if (rs.next()) userId = rs.getInt(1);
                    }
                    if (userId < 0) continue;

                    // Insert the event
                    insertEvent.setInt(1, userId);
                    insertEvent.setString(2, ip);
                    insertEvent.setString(3, ts);
                    insertEvent.setString(4, status);
                    insertEvent.addBatch();
                }
                insertEvent.executeBatch();
            }
            conn.commit();
        }
    }
}
