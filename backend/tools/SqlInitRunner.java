import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

public class SqlInitRunner {

    public static void main(String[] args) throws Exception {
        if (args.length < 5) {
            System.out.println("Usage: SqlInitRunner <host> <port> <username> <password> <sqlFile>");
            return;
        }
        String host = args[0];
        String port = args[1];
        String username = args[2];
        String password = args[3];
        String sqlFile = args[4];

        String jdbcUrl = "jdbc:mysql://" + host + ":" + port + "/?useUnicode=true&characterEncoding=utf8&serverTimezone=Asia/Shanghai&allowPublicKeyRetrieval=true&useSSL=false";

        String content = Files.readString(Paths.get(sqlFile), StandardCharsets.UTF_8);
        if (!content.isEmpty() && content.charAt(0) == '\uFEFF') {
            content = content.substring(1);
        }
        List<String> statements = splitStatements(content);

        try (Connection connection = DriverManager.getConnection(jdbcUrl, username, password);
             Statement statement = connection.createStatement()) {
            for (String sql : statements) {
                statement.execute(sql);
            }
        }
        System.out.println("SQL init finished, statements: " + statements.size());
    }

    private static List<String> splitStatements(String content) {
        List<String> results = new ArrayList<>();
        StringBuilder builder = new StringBuilder();
        boolean inSingleQuote = false;

        String[] lines = content.replace("\r", "").split("\n");
        for (String line : lines) {
            String trim = line.trim();
            if (trim.startsWith("--") || trim.isEmpty()) {
                continue;
            }
            for (int i = 0; i < line.length(); i++) {
                char ch = line.charAt(i);
                if (ch == '\'') {
                    inSingleQuote = !inSingleQuote;
                }
                if (ch == ';' && !inSingleQuote) {
                    String sql = builder.toString().trim();
                    if (!sql.isEmpty()) {
                        results.add(sql);
                    }
                    builder.setLength(0);
                } else {
                    builder.append(ch);
                }
            }
            builder.append('\n');
        }
        String last = builder.toString().trim();
        if (!last.isEmpty()) {
            results.add(last);
        }
        return results;
    }
}
