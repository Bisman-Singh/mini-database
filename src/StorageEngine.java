import java.io.*;
import java.util.*;

public class StorageEngine {
    private String dataDir;

    public StorageEngine(String dataDir) {
        this.dataDir = dataDir;
        new File(dataDir).mkdirs();
    }

    public void saveTable(Table table) throws IOException {
        File file = new File(dataDir, table.getName() + ".csv");
        try (PrintWriter pw = new PrintWriter(new FileWriter(file))) {
            List<String> colNames = table.getColumnNames();
            List<String> colTypes = table.getColumnTypes();

            StringBuilder header = new StringBuilder();
            for (int i = 0; i < colNames.size(); i++) {
                if (i > 0) header.append(",");
                header.append(colNames.get(i)).append(":").append(colTypes.get(i));
            }
            pw.println(header);

            for (Map<String, String> row : table.getRows()) {
                StringBuilder line = new StringBuilder();
                for (int i = 0; i < colNames.size(); i++) {
                    if (i > 0) line.append(",");
                    String val = row.get(colNames.get(i));
                    line.append(escapeCsv(val != null ? val : ""));
                }
                pw.println(line);
            }
        }
    }

    public Table loadTable(String tableName) throws IOException {
        File file = new File(dataDir, tableName + ".csv");
        if (!file.exists()) return null;

        try (BufferedReader br = new BufferedReader(new FileReader(file))) {
            String headerLine = br.readLine();
            if (headerLine == null) return null;

            String[] colDefs = headerLine.split(",");
            List<String> colNames = new ArrayList<>();
            List<String> colTypes = new ArrayList<>();

            for (String def : colDefs) {
                String[] parts = def.split(":");
                colNames.add(parts[0]);
                colTypes.add(parts.length > 1 ? parts[1] : "STRING");
            }

            Table table = new Table(tableName, colNames, colTypes);

            String line;
            while ((line = br.readLine()) != null) {
                List<String> values = parseCsvLine(line);
                if (values.size() == colNames.size()) {
                    table.insert(values);
                }
            }

            return table;
        }
    }

    public void deleteTable(String tableName) {
        File file = new File(dataDir, tableName + ".csv");
        file.delete();
    }

    public List<String> listTables() {
        List<String> tables = new ArrayList<>();
        File dir = new File(dataDir);
        File[] files = dir.listFiles((d, name) -> name.endsWith(".csv"));
        if (files != null) {
            for (File f : files) {
                String name = f.getName();
                tables.add(name.substring(0, name.length() - 4));
            }
        }
        return tables;
    }

    private String escapeCsv(String value) {
        if (value.contains(",") || value.contains("\"") || value.contains("\n")) {
            return "\"" + value.replace("\"", "\"\"") + "\"";
        }
        return value;
    }

    private List<String> parseCsvLine(String line) {
        List<String> values = new ArrayList<>();
        StringBuilder current = new StringBuilder();
        boolean inQuotes = false;

        for (int i = 0; i < line.length(); i++) {
            char c = line.charAt(i);
            if (inQuotes) {
                if (c == '"') {
                    if (i + 1 < line.length() && line.charAt(i + 1) == '"') {
                        current.append('"');
                        i++;
                    } else {
                        inQuotes = false;
                    }
                } else {
                    current.append(c);
                }
            } else {
                if (c == '"') {
                    inQuotes = true;
                } else if (c == ',') {
                    values.add(current.toString());
                    current.setLength(0);
                } else {
                    current.append(c);
                }
            }
        }
        values.add(current.toString());
        return values;
    }
}
