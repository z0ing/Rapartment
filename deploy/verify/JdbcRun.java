import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

/**
 * 没有 mysql 命令行客户端时的临时出口：对 deploy/.env 里那台 VM 库执行 DDL 或查询。
 * 口令走环境变量，不写进命令行历史，也不进任何文件。
 *
 *   export DB_URL='jdbc:mysql://192.168.12.129:3306/rapartment?useSSL=false&allowPublicKeyRetrieval=true' DB_USER=root DB_PASS=xxx
 *   java -cp ~/.m2/repository/com/mysql/mysql-connector-j/9.1.0/mysql-connector-j-9.1.0.jar \
 *        deploy/verify/JdbcRun.java --file deploy/init/rapartment.sql --only contract_file
 *   java -cp <同上> deploy/verify/JdbcRun.java --query 'select id, object_key, file_size from contract_file'
 *   java -cp <同上> deploy/verify/JdbcRun.java --update 'delete from contract_review where id = 1'
 *
 * --only 的意义：整份 rapartment.sql 是带 DROP TABLE 的种子转储，在跑着数据的库上全量重放等于重置环境；
 * 增表时只挑出目标表那几条执行，DDL 的唯一出处仍然是 init 转储本身。
 */
public class JdbcRun {

    public static void main(String[] args) throws Exception {
        String url = env("DB_URL"), user = env("DB_USER"), pass = env("DB_PASS");
        String file = null, only = null, query = null, update = null;
        for (int i = 0; i < args.length; i++) {
            switch (args[i]) {
                case "--file" -> file = args[++i];
                case "--only" -> only = args[++i];
                case "--query" -> query = args[++i];
                case "--update" -> update = args[++i];
                default -> throw new IllegalArgumentException("未知参数: " + args[i]);
            }
        }
        if (url == null || user == null || pass == null) {
            throw new IllegalStateException("DB_URL / DB_USER / DB_PASS 三个环境变量要先导出");
        }
        try (Connection c = DriverManager.getConnection(url, user, pass)) {
            if (file != null) {
                runDdl(c, Files.readString(Path.of(file)), only);
            }
            if (query != null) {
                runQuery(c, query);
            }
            // 删自己跑测留下的脏行用的；没有 --query/--file 时不会碰库
            if (update != null) {
                try (Statement s = c.createStatement()) {
                    System.out.println("影响行数: " + s.executeUpdate(update));
                }
            }
        }
    }

    private static void runDdl(Connection c, String script, String only) throws Exception {
        int hit = 0;
        for (String stmt : split(script)) {
            if (only != null && !stmt.matches("(?is).*\\b" + only + "\\b.*")) continue;
            try (Statement s = c.createStatement()) {
                s.execute(stmt);
                hit++;
                System.out.println("[ok] " + stmt.lines().findFirst().orElse("") + "  -> 影响 " + s.getUpdateCount() + " 行");
            }
        }
        System.out.println("执行语句数: " + hit);
    }

    private static void runQuery(Connection c, String sql) throws Exception {
        try (Statement s = c.createStatement(); ResultSet rs = s.executeQuery(sql)) {
            ResultSetMetaData md = rs.getMetaData();
            StringBuilder head = new StringBuilder();
            for (int i = 1; i <= md.getColumnCount(); i++) head.append(md.getColumnLabel(i)).append(" | ");
            System.out.println(head);
            int rows = 0;
            while (rs.next()) {
                StringBuilder line = new StringBuilder();
                for (int i = 1; i <= md.getColumnCount(); i++) line.append(rs.getString(i)).append(" | ");
                System.out.println(line);
                rows++;
            }
            System.out.println("行数: " + rows);
        }
    }

    /** 按行累加、遇行尾分号收尾。够用即可：DDL 段里没有跨行的字符串常量 */
    private static List<String> split(String script) {
        List<String> out = new ArrayList<>();
        StringBuilder cur = new StringBuilder();
        for (String line : script.lines().toList()) {
            String t = line.trim();
            if (t.isEmpty() || t.startsWith("--") || t.startsWith("/*")) continue;
            cur.append(line).append('\n');
            if (t.endsWith(";")) {
                out.add(cur.toString().trim());
                cur.setLength(0);
            }
        }
        return out;
    }

    private static String env(String key) {
        return System.getenv(key);
    }
}
