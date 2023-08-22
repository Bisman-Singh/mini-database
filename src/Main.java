import java.io.*;
import java.util.*;

public class Main {
    private static final List<String> history = new ArrayList<>();

    public static void main(String[] args) {
        String dataDir = ".minidb_data";
        boolean demo = false;

        for (int i = 0; i < args.length; i++) {
            if (args[i].equals("--data-dir") && i + 1 < args.length) {
                dataDir = args[++i];
            } else if (args[i].equals("--demo")) {
                demo = true;
            } else if (args[i].equals("--help") || args[i].equals("-h")) {
                printHelp();
                return;
            }
        }

        if (demo) {
            runDemo();
            return;
        }

        Database db = new Database(dataDir);
        runRepl(db);
    }

    private static void runRepl(Database db) {
        System.out.println("╔══════════════════════════════════════════╗");
        System.out.println("║          Mini Database Engine            ║");
        System.out.println("╚══════════════════════════════════════════╝");
        System.out.println("Type SQL queries or 'help' for commands.");
        System.out.println();

        try (Scanner scanner = new Scanner(System.in)) {
            while (true) {
                System.out.print("minidb> ");
                if (!scanner.hasNextLine()) break;

                String line = scanner.nextLine().trim();
                if (line.isEmpty()) continue;

                history.add(line);

                switch (line.toLowerCase()) {
                    case "exit":
                    case "quit":
                    case "\\q":
                        System.out.println("Goodbye!");
                        return;
                    case "help":
                    case "\\h":
                        printReplHelp();
                        continue;
                    case "history":
                    case "\\hist":
                        printHistory();
                        continue;
                }

                try {
                    String result = db.execute(line);
                    System.out.println(result);
                } catch (Exception e) {
                    System.out.println("Error: " + e.getMessage());
                }
                System.out.println();
            }
        }
    }

    private static void runDemo() {
        System.out.println("╔══════════════════════════════════════════╗");
        System.out.println("║       Mini Database Engine - Demo        ║");
        System.out.println("╚══════════════════════════════════════════╝");
        System.out.println();

        Database db = new Database();

        String[] queries = {
            "CREATE TABLE employees (id INT, name STRING, department STRING, salary FLOAT)",
            "INSERT INTO employees VALUES (1, 'Alice', 'Engineering', 95000.00)",
            "INSERT INTO employees VALUES (2, 'Bob', 'Marketing', 72000.00)",
            "INSERT INTO employees VALUES (3, 'Charlie', 'Engineering', 88000.00)",
            "INSERT INTO employees VALUES (4, 'Diana', 'Sales', 67000.00)",
            "INSERT INTO employees VALUES (5, 'Eve', 'Engineering', 102000.00)",
            "INSERT INTO employees VALUES (6, 'Frank', 'Marketing', 78000.00)",
            "INSERT INTO employees VALUES (7, 'Grace', 'Sales', 71000.00)",
            "CREATE INDEX ON employees (department)",
            "SELECT * FROM employees",
            "SELECT name, salary FROM employees WHERE department = 'Engineering' ORDER BY salary DESC",
            "SELECT * FROM employees ORDER BY salary ASC LIMIT 3",
            "UPDATE employees SET salary = 75000.00 WHERE name = 'Bob'",
            "SELECT name, salary FROM employees WHERE name = 'Bob'",
            "DELETE FROM employees WHERE name = 'Diana'",
            "SELECT * FROM employees ORDER BY id ASC",
            "DROP TABLE employees"
        };

        for (String query : queries) {
            System.out.println("minidb> " + query);
            try {
                String result = db.execute(query);
                System.out.println(result);
            } catch (Exception e) {
                System.out.println("Error: " + e.getMessage());
            }
            System.out.println();
        }
    }

    private static void printHistory() {
        for (int i = 0; i < history.size(); i++) {
            System.out.printf("  %3d  %s%n", i + 1, history.get(i));
        }
    }

    private static void printReplHelp() {
        System.out.println("Commands:");
        System.out.println("  CREATE TABLE name (col TYPE, ...)   Create a table");
        System.out.println("  INSERT INTO name VALUES (v1, ...)   Insert a row");
        System.out.println("  SELECT cols FROM name [WHERE ...]   Query rows");
        System.out.println("  UPDATE name SET col = val [WHERE .] Update rows");
        System.out.println("  DELETE FROM name [WHERE ...]        Delete rows");
        System.out.println("  DROP TABLE name                     Drop a table");
        System.out.println("  CREATE INDEX ON name (col)          Create an index");
        System.out.println();
        System.out.println("  help / \\h      Show this help");
        System.out.println("  history / \\hist Show command history");
        System.out.println("  exit / quit     Exit the REPL");
    }

    private static void printHelp() {
        System.out.println("Mini Database Engine");
        System.out.println();
        System.out.println("Usage: java Main [options]");
        System.out.println();
        System.out.println("Options:");
        System.out.println("  --data-dir <dir>  Set data directory (default: .minidb_data)");
        System.out.println("  --demo            Run demo queries");
        System.out.println("  -h, --help        Show this help");
    }
}
