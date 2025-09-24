public class App {
    public static void main(String[] args) throws Exception {
        Database db = new Database("auth.db");
        new Migrator(db).migrate();

        String logPath = "auth.log";
        LogFileIngestor ing = new LogFileIngestor(db);
        ing.ensureSampleLog(logPath);  // creates a file if missing
        try (var conn = db.connect(); var st = conn.createStatement()) {    // clear old data
    st.executeUpdate("DELETE FROM login_events");
        }
        ing.ingest(logPath);// reads the file and creates rows

        AuthAnalyticsService svc = new AuthAnalyticsService(db);
        System.out.println("Top failing users:");
        for (var u : svc.topFailingUsers(5))
            System.out.printf("  %s -> %d fails%n", u.username, u.fails);

        System.out.println("\nTop failing IPs:");
        for (var ip : svc.topFailingIps(5))
            System.out.printf("  %s -> %d fails%n", ip.ip, ip.fails);

        svc.writeCsv("report.csv");
        System.out.println("\nGenerated files:");
        System.out.println("  - auth.db   (SQLite database)");
        System.out.println("  - auth.log  (input log; editable)");
        System.out.println("  - report.csv (summary output)");
    }
}
