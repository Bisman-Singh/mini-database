import java.util.*;

public class BTreeIndex {
    private static final int ORDER = 4;

    private static class BTreeNode {
        List<String> keys = new ArrayList<>();
        List<List<Integer>> values = new ArrayList<>();
        List<BTreeNode> children = new ArrayList<>();
        boolean isLeaf = true;
    }

    private BTreeNode root;

    public BTreeIndex() {
        this.root = new BTreeNode();
    }

    public void insert(String key, int rowIndex) {
        List<Integer> existing = find(root, key);
        if (existing != null) {
            if (!existing.contains(rowIndex)) {
                existing.add(rowIndex);
            }
            return;
        }

        if (root.keys.size() == 2 * ORDER - 1) {
            BTreeNode newRoot = new BTreeNode();
            newRoot.isLeaf = false;
            newRoot.children.add(root);
            splitChild(newRoot, 0);
            root = newRoot;
        }
        insertNonFull(root, key, rowIndex);
    }

    public List<Integer> search(String key) {
        List<Integer> result = find(root, key);
        return result != null ? new ArrayList<>(result) : new ArrayList<>();
    }

    public void remove(String key, int rowIndex) {
        removeFromNode(root, key, rowIndex);
    }

    private void removeFromNode(BTreeNode node, String key, int rowIndex) {
        int i = 0;
        while (i < node.keys.size() && node.keys.get(i).compareTo(key) < 0) {
            i++;
        }

        if (i < node.keys.size() && node.keys.get(i).equals(key)) {
            node.values.get(i).remove(Integer.valueOf(rowIndex));
            if (node.values.get(i).isEmpty()) {
                node.keys.remove(i);
                node.values.remove(i);
                if (!node.isLeaf && i < node.children.size()) {
                    node.children.remove(i);
                }
            }
            return;
        }

        if (!node.isLeaf && i < node.children.size()) {
            removeFromNode(node.children.get(i), key, rowIndex);
        }
    }

    private List<Integer> find(BTreeNode node, String key) {
        int i = 0;
        while (i < node.keys.size() && node.keys.get(i).compareTo(key) < 0) {
            i++;
        }

        if (i < node.keys.size() && node.keys.get(i).equals(key)) {
            return node.values.get(i);
        }

        if (node.isLeaf) return null;

        if (i < node.children.size()) {
            return find(node.children.get(i), key);
        }
        return null;
    }

    private void insertNonFull(BTreeNode node, String key, int rowIndex) {
        int i = node.keys.size() - 1;

        if (node.isLeaf) {
            int pos = 0;
            while (pos < node.keys.size() && node.keys.get(pos).compareTo(key) < 0) {
                pos++;
            }
            if (pos < node.keys.size() && node.keys.get(pos).equals(key)) {
                if (!node.values.get(pos).contains(rowIndex)) {
                    node.values.get(pos).add(rowIndex);
                }
            } else {
                node.keys.add(pos, key);
                List<Integer> list = new ArrayList<>();
                list.add(rowIndex);
                node.values.add(pos, list);
            }
        } else {
            while (i >= 0 && node.keys.get(i).compareTo(key) > 0) {
                i--;
            }
            i++;

            if (i < node.children.size()) {
                if (node.children.get(i).keys.size() == 2 * ORDER - 1) {
                    splitChild(node, i);
                    if (node.keys.get(i).compareTo(key) < 0) {
                        i++;
                    }
                }
                if (i < node.children.size()) {
                    insertNonFull(node.children.get(i), key, rowIndex);
                }
            }
        }
    }

    private void splitChild(BTreeNode parent, int index) {
        BTreeNode child = parent.children.get(index);
        BTreeNode newChild = new BTreeNode();
        newChild.isLeaf = child.isLeaf;

        int mid = ORDER - 1;
        if (mid >= child.keys.size()) return;

        String midKey = child.keys.get(mid);
        List<Integer> midValues = child.values.get(mid);

        for (int j = mid + 1; j < child.keys.size(); j++) {
            newChild.keys.add(child.keys.get(j));
            newChild.values.add(child.values.get(j));
        }

        if (!child.isLeaf) {
            for (int j = mid + 1; j < child.children.size(); j++) {
                newChild.children.add(child.children.get(j));
            }
            while (child.children.size() > mid + 1) {
                child.children.remove(child.children.size() - 1);
            }
        }

        while (child.keys.size() > mid) {
            child.keys.remove(child.keys.size() - 1);
            child.values.remove(child.values.size() - 1);
        }

        parent.keys.add(index, midKey);
        parent.values.add(index, midValues);
        parent.children.add(index + 1, newChild);
    }
}
