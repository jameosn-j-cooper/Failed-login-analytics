import java.sql.*;
import java.util.*;

public class AuthAnalyticsService {
    private final Database db;
    public AuthAnalyticsService(Database db) { this.db = db; }

    public List<UserFail> topFailingUsers(int limit) throws SQLException {
        String sql = """
            SELECT u.username, COUNT(*) AS fails
            FROM login_events e
            JOIN users u ON u.id = e.user_id
            WHERE e.status='FAIL'
            GROUP BY u.username
            ORDER BY fails DESC
            LIMIT ?
        """;
        try (Connection c = db.connect();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, limit);
            try (ResultSet rs = ps.executeQuery()) {
                List<UserFail> out = new ArrayList<>();
                while (rs.next()) out.add(new UserFail(rs.getString(1), rs.getInt(2)));
                return out;
            }
        }
    }

    public List<IpFail> topFailingIps(int limit) throws SQLException {
        String sql = """
            SELECT ip, COUNT(*) AS fails
            FROM login_events
            WHERE status='FAIL'
            GROUP BY ip
            ORDER BY fails DESC
            LIMIT ?
        """;
        try (Connection c = db.connect();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, limit);
            try (ResultSet rs = ps.executeQuery()) {
                List<IpFail> out = new ArrayList<>();
                while (rs.next()) out.add(new IpFail(rs.getString(1), rs.getInt(2)));
                return out;
            }
        }
    }

    public void writeCsv(String path) throws Exception {
        List<UserFail> u = topFailingUsers(10);
        List<IpFail> i = topFailingIps(10);
        try (java.io.PrintWriter pw = new java.io.PrintWriter(path)) {
            pw.println("section,key,value");
            for (var x : u) pw.printf("user,%s,%d%n", x.username, x.fails);
            for (var x : i) pw.printf("ip,%s,%d%n", x.ip, x.fails);
        }
    }

    public static final class UserFail { public final String username; public final int fails;
        public UserFail(String u, int f){username=u;fails=f;} }
    public static final class IpFail   { public final String ip; public final int fails;
        public IpFail(String i, int f){ip=i;fails=f;} }
}
