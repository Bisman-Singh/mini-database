import java.util.*;
import java.util.stream.*;

public class Table {
    private String name;
    private List<String> columnNames;
    private List<String> columnTypes;
    private List<Map<String, String>> rows;
    private Map<String, BTreeIndex> indexes;

    public Table(String name, List<String> columnNames, List<String> columnTypes) {
        this.name = name;
        this.columnNames = new ArrayList<>(columnNames);
        this.columnTypes = new ArrayList<>(columnTypes);
        this.rows = new ArrayList<>();
        this.indexes = new HashMap<>();
    }

    public String getName() { return name; }
    public List<String> getColumnNames() { return Collections.unmodifiableList(columnNames); }
    public List<String> getColumnTypes() { return Collections.unmodifiableList(columnTypes); }
    public List<Map<String, String>> getRows() { return rows; }
    public Map<String, BTreeIndex> getIndexes() { return indexes; }

    public void insert(List<String> values) {
        if (values.size() != columnNames.size()) {
            throw new IllegalArgumentException(
                "Expected " + columnNames.size() + " values, got " + values.size());
        }

        for (int i = 0; i < values.size(); i++) {
            validateType(columnTypes.get(i), values.get(i), columnNames.get(i));
        }

        Map<String, String> row = new LinkedHashMap<>();
        for (int i = 0; i < columnNames.size(); i++) {
            row.put(columnNames.get(i), values.get(i));
        }
        int rowIndex = rows.size();
        rows.add(row);

        for (Map.Entry<String, BTreeIndex> entry : indexes.entrySet()) {
            String col = entry.getKey();
            entry.getValue().insert(row.get(col), rowIndex);
        }
    }

    public List<Map<String, String>> select(List<String> columns, String whereCol,
                                              String whereVal, String orderCol,
                                              boolean ascending, int limit) {
        List<String> selectCols = columns;
        if (selectCols == null || selectCols.isEmpty() ||
            (selectCols.size() == 1 && selectCols.get(0).equals("*"))) {
            selectCols = columnNames;
        }

        for (String col : selectCols) {
            if (!columnNames.contains(col)) {
                throw new IllegalArgumentException("Unknown column: " + col);
            }
        }

        Stream<Map<String, String>> stream;

        if (whereCol != null && indexes.containsKey(whereCol)) {
            BTreeIndex index = indexes.get(whereCol);
            List<Integer> rowIndices = index.search(whereVal);
            stream = rowIndices.stream()
                .filter(i -> i < rows.size())
                .map(rows::get);
        } else if (whereCol != null) {
            stream = rows.stream().filter(row -> {
                String val = row.get(whereCol);
                return val != null && val.equals(whereVal);
            });
        } else {
            stream = rows.stream();
        }

        List<Map<String, String>> result = stream.collect(Collectors.toList());

        if (orderCol != null) {
            if (!columnNames.contains(orderCol)) {
                throw new IllegalArgumentException("Unknown column: " + orderCol);
            }
            int typeIdx = columnNames.indexOf(orderCol);
            String type = columnTypes.get(typeIdx);
            Comparator<Map<String, String>> cmp = (a, b) -> {
                String va = a.get(orderCol);
                String vb = b.get(orderCol);
                if (va == null && vb == null) return 0;
                if (va == null) return -1;
                if (vb == null) return 1;
                return compareValues(va, vb, type);
            };
            if (!ascending) cmp = cmp.reversed();
            result.sort(cmp);
        }

        if (limit > 0 && limit < result.size()) {
            result = result.subList(0, limit);
        }

        final List<String> finalCols = selectCols;
        return result.stream().map(row -> {
            Map<String, String> projected = new LinkedHashMap<>();
            for (String col : finalCols) {
                projected.put(col, row.get(col));
            }
            return projected;
        }).collect(Collectors.toList());
    }

    public int update(String setCol, String setVal, String whereCol, String whereVal) {
        if (!columnNames.contains(setCol)) {
            throw new IllegalArgumentException("Unknown column: " + setCol);
        }
        int typeIdx = columnNames.indexOf(setCol);
        validateType(columnTypes.get(typeIdx), setVal, setCol);

        int count = 0;
        for (int i = 0; i < rows.size(); i++) {
            Map<String, String> row = rows.get(i);
            if (whereCol == null || (row.get(whereCol) != null && row.get(whereCol).equals(whereVal))) {
                String oldVal = row.get(setCol);
                row.put(setCol, setVal);
                count++;

                if (indexes.containsKey(setCol)) {
                    indexes.get(setCol).remove(oldVal, i);
                    indexes.get(setCol).insert(setVal, i);
                }
            }
        }
        return count;
    }

    public int delete(String whereCol, String whereVal) {
        int count = 0;
        Iterator<Map<String, String>> it = rows.iterator();
        int idx = 0;
        List<Integer> removedIndices = new ArrayList<>();

        while (it.hasNext()) {
            Map<String, String> row = it.next();
            if (whereCol == null || (row.get(whereCol) != null && row.get(whereCol).equals(whereVal))) {
                it.remove();
                removedIndices.add(idx);
                count++;
            }
            idx++;
        }

        if (!removedIndices.isEmpty()) {
            rebuildIndexes();
        }

        return count;
    }

    public void createIndex(String column) {
        if (!columnNames.contains(column)) {
            throw new IllegalArgumentException("Unknown column: " + column);
        }
        BTreeIndex index = new BTreeIndex();
        for (int i = 0; i < rows.size(); i++) {
            String val = rows.get(i).get(column);
            if (val != null) {
                index.insert(val, i);
            }
        }
        indexes.put(column, index);
    }

    private void rebuildIndexes() {
        for (Map.Entry<String, BTreeIndex> entry : indexes.entrySet()) {
            String col = entry.getKey();
            BTreeIndex newIndex = new BTreeIndex();
            for (int i = 0; i < rows.size(); i++) {
                String val = rows.get(i).get(col);
                if (val != null) {
                    newIndex.insert(val, i);
                }
            }
            entry.setValue(newIndex);
        }
    }

    private int compareValues(String a, String b, String type) {
        try {
            return switch (type.toUpperCase()) {
                case "INT" -> Integer.compare(Integer.parseInt(a), Integer.parseInt(b));
                case "FLOAT" -> Double.compare(Double.parseDouble(a), Double.parseDouble(b));
                default -> a.compareTo(b);
            };
        } catch (NumberFormatException e) {
            return a.compareTo(b);
        }
    }

    private void validateType(String type, String value, String colName) {
        try {
            switch (type.toUpperCase()) {
                case "INT":
                    Integer.parseInt(value);
                    break;
                case "FLOAT":
                    Double.parseDouble(value);
                    break;
                case "STRING":
                    break;
                default:
                    throw new IllegalArgumentException("Unknown type: " + type);
            }
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException(
                "Invalid " + type + " value for column " + colName + ": " + value);
        }
    }
}
