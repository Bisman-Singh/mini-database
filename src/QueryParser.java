import java.util.*;
import java.util.regex.*;

public class QueryParser {

    public enum QueryType {
        CREATE_TABLE, INSERT, SELECT, UPDATE, DELETE, DROP_TABLE, CREATE_INDEX
    }

    public static class Query {
        public QueryType type;
        public String tableName;
        public List<String> columnNames;
        public List<String> columnTypes;
        public List<String> values;
        public List<String> selectColumns;
        public String whereColumn;
        public String whereValue;
        public String setColumn;
        public String setValue;
        public String orderColumn;
        public boolean ascending = true;
        public int limit = -1;
        public String indexColumn;
    }

    public Query parse(String sql) {
        sql = sql.trim();
        if (sql.endsWith(";")) sql = sql.substring(0, sql.length() - 1).trim();

        String upper = sql.toUpperCase();

        if (upper.startsWith("CREATE TABLE")) {
            return parseCreateTable(sql);
        } else if (upper.startsWith("INSERT INTO")) {
            return parseInsert(sql);
        } else if (upper.startsWith("SELECT")) {
            return parseSelect(sql);
        } else if (upper.startsWith("UPDATE")) {
            return parseUpdate(sql);
        } else if (upper.startsWith("DELETE FROM")) {
            return parseDelete(sql);
        } else if (upper.startsWith("DROP TABLE")) {
            return parseDropTable(sql);
        } else if (upper.startsWith("CREATE INDEX")) {
            return parseCreateIndex(sql);
        }

        throw new IllegalArgumentException("Unrecognized query: " + sql);
    }

    private Query parseCreateTable(String sql) {
        Pattern p = Pattern.compile(
            "(?i)CREATE\\s+TABLE\\s+(\\w+)\\s*\\((.+)\\)", Pattern.DOTALL);
        Matcher m = p.matcher(sql);
        if (!m.find()) throw new IllegalArgumentException("Invalid CREATE TABLE syntax");

        Query q = new Query();
        q.type = QueryType.CREATE_TABLE;
        q.tableName = m.group(1);
        q.columnNames = new ArrayList<>();
        q.columnTypes = new ArrayList<>();

        String[] cols = m.group(2).split(",");
        for (String col : cols) {
            String[] parts = col.trim().split("\\s+");
            if (parts.length < 2) throw new IllegalArgumentException("Invalid column definition: " + col);
            q.columnNames.add(parts[0]);
            q.columnTypes.add(parts[1].toUpperCase());
        }
        return q;
    }

    private Query parseInsert(String sql) {
        Pattern p = Pattern.compile(
            "(?i)INSERT\\s+INTO\\s+(\\w+)\\s+VALUES\\s*\\((.+)\\)");
        Matcher m = p.matcher(sql);
        if (!m.find()) throw new IllegalArgumentException("Invalid INSERT syntax");

        Query q = new Query();
        q.type = QueryType.INSERT;
        q.tableName = m.group(1);
        q.values = new ArrayList<>();

        String[] vals = m.group(2).split(",");
        for (String val : vals) {
            val = val.trim();
            if ((val.startsWith("'") && val.endsWith("'")) ||
                (val.startsWith("\"") && val.endsWith("\""))) {
                val = val.substring(1, val.length() - 1);
            }
            q.values.add(val);
        }
        return q;
    }

    private Query parseSelect(String sql) {
        Query q = new Query();
        q.type = QueryType.SELECT;

        Pattern p = Pattern.compile(
            "(?i)SELECT\\s+(.+?)\\s+FROM\\s+(\\w+)" +
            "(?:\\s+WHERE\\s+(\\w+)\\s*=\\s*(.+?))?" +
            "(?:\\s+ORDER\\s+BY\\s+(\\w+)(?:\\s+(ASC|DESC))?)?" +
            "(?:\\s+LIMIT\\s+(\\d+))?\\s*$");
        Matcher m = p.matcher(sql);
        if (!m.find()) throw new IllegalArgumentException("Invalid SELECT syntax");

        String colsPart = m.group(1).trim();
        q.selectColumns = new ArrayList<>();
        if (colsPart.equals("*")) {
            q.selectColumns.add("*");
        } else {
            for (String c : colsPart.split(",")) {
                q.selectColumns.add(c.trim());
            }
        }

        q.tableName = m.group(2);

        if (m.group(3) != null) {
            q.whereColumn = m.group(3);
            String val = m.group(4).trim();
            if ((val.startsWith("'") && val.endsWith("'")) ||
                (val.startsWith("\"") && val.endsWith("\""))) {
                val = val.substring(1, val.length() - 1);
            }
            q.whereValue = val;
        }

        if (m.group(5) != null) {
            q.orderColumn = m.group(5);
            q.ascending = m.group(6) == null || m.group(6).equalsIgnoreCase("ASC");
        }

        if (m.group(7) != null) {
            q.limit = Integer.parseInt(m.group(7));
        }

        return q;
    }

    private Query parseUpdate(String sql) {
        Pattern p = Pattern.compile(
            "(?i)UPDATE\\s+(\\w+)\\s+SET\\s+(\\w+)\\s*=\\s*(.+?)(?:\\s+WHERE\\s+(\\w+)\\s*=\\s*(.+))?$");
        Matcher m = p.matcher(sql);
        if (!m.find()) throw new IllegalArgumentException("Invalid UPDATE syntax");

        Query q = new Query();
        q.type = QueryType.UPDATE;
        q.tableName = m.group(1);
        q.setColumn = m.group(2);
        q.setValue = stripQuotes(m.group(3).trim());

        if (m.group(4) != null) {
            q.whereColumn = m.group(4);
            q.whereValue = stripQuotes(m.group(5).trim());
        }
        return q;
    }

    private Query parseDelete(String sql) {
        Pattern p = Pattern.compile(
            "(?i)DELETE\\s+FROM\\s+(\\w+)(?:\\s+WHERE\\s+(\\w+)\\s*=\\s*(.+))?$");
        Matcher m = p.matcher(sql);
        if (!m.find()) throw new IllegalArgumentException("Invalid DELETE syntax");

        Query q = new Query();
        q.type = QueryType.DELETE;
        q.tableName = m.group(1);

        if (m.group(2) != null) {
            q.whereColumn = m.group(2);
            q.whereValue = stripQuotes(m.group(3).trim());
        }
        return q;
    }

    private Query parseDropTable(String sql) {
        Pattern p = Pattern.compile("(?i)DROP\\s+TABLE\\s+(\\w+)");
        Matcher m = p.matcher(sql);
        if (!m.find()) throw new IllegalArgumentException("Invalid DROP TABLE syntax");

        Query q = new Query();
        q.type = QueryType.DROP_TABLE;
        q.tableName = m.group(1);
        return q;
    }

    private Query parseCreateIndex(String sql) {
        Pattern p = Pattern.compile("(?i)CREATE\\s+INDEX\\s+ON\\s+(\\w+)\\s*\\((\\w+)\\)");
        Matcher m = p.matcher(sql);
        if (!m.find()) throw new IllegalArgumentException("Invalid CREATE INDEX syntax");

        Query q = new Query();
        q.type = QueryType.CREATE_INDEX;
        q.tableName = m.group(1);
        q.indexColumn = m.group(2);
        return q;
    }

    private String stripQuotes(String val) {
        if ((val.startsWith("'") && val.endsWith("'")) ||
            (val.startsWith("\"") && val.endsWith("\""))) {
            return val.substring(1, val.length() - 1);
        }
        return val;
    }
}
