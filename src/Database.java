import java.io.*;
import java.util.*;

public class Database {
    private Map<String, Table> tables;
    private StorageEngine storage;

    public Database(String dataDir) {
        this.tables = new LinkedHashMap<>();
        this.storage = new StorageEngine(dataDir);
        loadAllTables();
    }

    public Database() {
        this.tables = new LinkedHashMap<>();
        this.storage = null;
    }

    private void loadAllTables() {
        if (storage == null) return;
        for (String name : storage.listTables()) {
            try {
                Table t = storage.loadTable(name);
                if (t != null) tables.put(name, t);
            } catch (IOException e) {
                System.err.println("Warning: could not load table " + name + ": " + e.getMessage());
            }
        }
    }

    public String execute(String sql) {
        QueryParser parser = new QueryParser();
        QueryParser.Query query = parser.parse(sql);

        return switch (query.type) {
            case CREATE_TABLE -> executeCreateTable(query);
            case INSERT -> executeInsert(query);
            case SELECT -> executeSelect(query);
            case UPDATE -> executeUpdate(query);
            case DELETE -> executeDelete(query);
            case DROP_TABLE -> executeDropTable(query);
            case CREATE_INDEX -> executeCreateIndex(query);
        };
    }

    private String executeCreateTable(QueryParser.Query q) {
        if (tables.containsKey(q.tableName)) {
            return "Error: Table '" + q.tableName + "' already exists.";
        }
        Table table = new Table(q.tableName, q.columnNames, q.columnTypes);
        tables.put(q.tableName, table);
        persist(q.tableName);
        return "Table '" + q.tableName + "' created.";
    }

    private String executeInsert(QueryParser.Query q) {
        Table table = getTable(q.tableName);
        if (table == null) return "Error: Table '" + q.tableName + "' not found.";

        try {
            table.insert(q.values);
            persist(q.tableName);
            return "1 row inserted.";
        } catch (IllegalArgumentException e) {
            return "Error: " + e.getMessage();
        }
    }

    private String executeSelect(QueryParser.Query q) {
        Table table = getTable(q.tableName);
        if (table == null) return "Error: Table '" + q.tableName + "' not found.";

        try {
            List<Map<String, String>> results = table.select(
                q.selectColumns, q.whereColumn, q.whereValue,
                q.orderColumn, q.ascending, q.limit);

            if (results.isEmpty()) {
                return "(0 rows)";
            }

            return formatTable(results);
        } catch (IllegalArgumentException e) {
            return "Error: " + e.getMessage();
        }
    }

    private String executeUpdate(QueryParser.Query q) {
        Table table = getTable(q.tableName);
        if (table == null) return "Error: Table '" + q.tableName + "' not found.";

        try {
            int count = table.update(q.setColumn, q.setValue, q.whereColumn, q.whereValue);
            persist(q.tableName);
            return count + " row(s) updated.";
        } catch (IllegalArgumentException e) {
            return "Error: " + e.getMessage();
        }
    }

    private String executeDelete(QueryParser.Query q) {
        Table table = getTable(q.tableName);
        if (table == null) return "Error: Table '" + q.tableName + "' not found.";

        int count = table.delete(q.whereColumn, q.whereValue);
        persist(q.tableName);
        return count + " row(s) deleted.";
    }

    private String executeDropTable(QueryParser.Query q) {
        if (!tables.containsKey(q.tableName)) {
            return "Error: Table '" + q.tableName + "' not found.";
        }
        tables.remove(q.tableName);
        if (storage != null) storage.deleteTable(q.tableName);
        return "Table '" + q.tableName + "' dropped.";
    }

    private String executeCreateIndex(QueryParser.Query q) {
        Table table = getTable(q.tableName);
        if (table == null) return "Error: Table '" + q.tableName + "' not found.";

        try {
            table.createIndex(q.indexColumn);
            return "Index created on " + q.tableName + "(" + q.indexColumn + ").";
        } catch (IllegalArgumentException e) {
            return "Error: " + e.getMessage();
        }
    }

    private Table getTable(String name) {
        return tables.get(name);
    }

    private void persist(String tableName) {
        if (storage == null) return;
        try {
            storage.saveTable(tables.get(tableName));
        } catch (IOException e) {
            System.err.println("Warning: could not save table " + tableName + ": " + e.getMessage());
        }
    }

    private String formatTable(List<Map<String, String>> rows) {
        if (rows.isEmpty()) return "(0 rows)";

        List<String> columns = new ArrayList<>(rows.get(0).keySet());
        Map<String, Integer> widths = new LinkedHashMap<>();

        for (String col : columns) {
            widths.put(col, col.length());
        }
        for (Map<String, String> row : rows) {
            for (String col : columns) {
                String val = row.getOrDefault(col, "NULL");
                widths.put(col, Math.max(widths.get(col), val.length()));
            }
        }

        StringBuilder sb = new StringBuilder();

        sb.append("┌");
        for (int i = 0; i < columns.size(); i++) {
            if (i > 0) sb.append("┬");
            sb.append("─".repeat(widths.get(columns.get(i)) + 2));
        }
        sb.append("┐\n");

        sb.append("│");
        for (String col : columns) {
            sb.append(" ").append(padRight(col, widths.get(col))).append(" │");
        }
        sb.append("\n");

        sb.append("├");
        for (int i = 0; i < columns.size(); i++) {
            if (i > 0) sb.append("┼");
            sb.append("─".repeat(widths.get(columns.get(i)) + 2));
        }
        sb.append("┤\n");

        for (Map<String, String> row : rows) {
            sb.append("│");
            for (String col : columns) {
                String val = row.getOrDefault(col, "NULL");
                sb.append(" ").append(padRight(val, widths.get(col))).append(" │");
            }
            sb.append("\n");
        }

        sb.append("└");
        for (int i = 0; i < columns.size(); i++) {
            if (i > 0) sb.append("┴");
            sb.append("─".repeat(widths.get(columns.get(i)) + 2));
        }
        sb.append("┘\n");

        sb.append("(").append(rows.size()).append(" row").append(rows.size() != 1 ? "s" : "").append(")");

        return sb.toString();
    }

    private String padRight(String s, int width) {
        if (s.length() >= width) return s;
        return s + " ".repeat(width - s.length());
    }
}
