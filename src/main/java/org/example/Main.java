package org.example;



import java.io.*;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Collectors;

/**
 * Simple Inventory Management System - Single File Version
 * ---------------------------------------------------------
 * Features:
 *  - Add, List, Update, Delete, Search products
 *  - Save / Load inventory to CSV file
 *  - Works entirely from console
 *
 * Author: Bharath (ChatGPT)
 */

public class Main {

    // === Product class ===
    static class Product {
        private int id;
        private String name;
        private int quantity;
        private double price;

        public Product(int id, String name, int quantity, double price) {
            this.id = id;
            this.name = name.trim();
            this.quantity = quantity;
            this.price = price;
        }

        public int getId() { return id; }
        public String getName() { return name; }
        public int getQuantity() { return quantity; }
        public double getPrice() { return price; }

        public void setName(String name) { this.name = name.trim(); }
        public void setQuantity(int quantity) { this.quantity = quantity; }
        public void setPrice(double price) { this.price = price; }

        @Override
        public String toString() {
            return String.format("ID: %d | Name: %s | Qty: %d | Price: %.2f", id, name, quantity, price);
        }
    }

    // === InventoryService ===
    static class InventoryService {
        private final Map<Integer, Product> products = new LinkedHashMap<>();
        private final AtomicInteger idSequence = new AtomicInteger(1);

        public Product addProduct(String name, int quantity, double price) {
            int id = idSequence.getAndIncrement();
            Product p = new Product(id, name, quantity, price);
            products.put(id, p);
            return p;
        }

        public boolean updateProduct(int id, String name, Integer qty, Double price) {
            Product p = products.get(id);
            if (p == null) return false;
            if (name != null && !name.isBlank()) p.setName(name);
            if (qty != null) p.setQuantity(qty);
            if (price != null) p.setPrice(price);
            return true;
        }

        public boolean removeProduct(int id) {
            return products.remove(id) != null;
        }

        public List<Product> listProducts() {
            return new ArrayList<>(products.values());
        }

        public List<Product> searchByName(String term) {
            String q = term.toLowerCase();
            return products.values().stream()
                    .filter(p -> p.getName().toLowerCase().contains(q))
                    .collect(Collectors.toList());
        }

        public Optional<Product> findById(int id) {
            return Optional.ofNullable(products.get(id));
        }

        public void clearAll() {
            products.clear();
            idSequence.set(1);
        }

        public Map<Integer, Product> getProductsMap() {
            return products;
        }

        public void setNextId(int nextId) {
            idSequence.set(nextId);
        }
    }

    // === CSV Persistence ===
    static class CsvPersistence {
        private static final String SEP = ",";

        public static void saveToCsv(Path file, InventoryService inventory) throws IOException {
            try (BufferedWriter bw = Files.newBufferedWriter(file)) {
                bw.write("id,name,quantity,price");
                bw.newLine();
                for (Product p : inventory.getProductsMap().values()) {
                    bw.write(String.format("%d,%s,%d,%.2f",
                            p.getId(), escape(p.getName()), p.getQuantity(), p.getPrice()));
                    bw.newLine();
                }
            }
        }

        public static void loadFromCsv(Path file, InventoryService inventory) throws IOException {
            if (!Files.exists(file)) return;
            try (BufferedReader br = Files.newBufferedReader(file)) {
                String header = br.readLine();
                inventory.clearAll();
                int maxId = 0;
                String line;
                while ((line = br.readLine()) != null) {
                    String[] parts = splitCsvLine(line);
                    if (parts.length < 4) continue;
                    int id = Integer.parseInt(parts[0]);
                    String name = unescape(parts[1]);
                    int qty = Integer.parseInt(parts[2]);
                    double price = Double.parseDouble(parts[3]);
                    Product p = new Product(id, name, qty, price);
                    inventory.getProductsMap().put(id, p);
                    if (id > maxId) maxId = id;
                }
                inventory.setNextId(maxId + 1);
            }
        }

        private static String escape(String s) {
            if (s.contains(",") || s.contains("\"")) {
                s = s.replace("\"", "\"\"");
                return "\"" + s + "\"";
            }
            return s;
        }

        private static String unescape(String s) {
            s = s.trim();
            if (s.startsWith("\"") && s.endsWith("\""))
                s = s.substring(1, s.length() - 1).replace("\"\"", "\"");
            return s;
        }

        private static String[] splitCsvLine(String line) {
            List<String> parts = new ArrayList<>();
            boolean inQuotes = false;
            StringBuilder cur = new StringBuilder();
            for (int i = 0; i < line.length(); i++) {
                char ch = line.charAt(i);
                if (ch == '"') {
                    if (inQuotes && i + 1 < line.length() && line.charAt(i + 1) == '"') {
                        cur.append('"');
                        i++;
                    } else {
                        inQuotes = !inQuotes;
                    }
                } else if (ch == ',' && !inQuotes) {
                    parts.add(cur.toString());
                    cur.setLength(0);
                } else {
                    cur.append(ch);
                }
            }
            parts.add(cur.toString());
            return parts.toArray(new String[0]);
        }
    }

    // === Main CLI ===
    public static void main(String[] args) {
        InventoryService service = new InventoryService();
        Path dataFile = Paths.get("inventory.csv");

        try {
            CsvPersistence.loadFromCsv(dataFile, service);
            System.out.println("Loaded inventory from " + dataFile.toAbsolutePath());
        } catch (Exception e) {
            System.out.println("No existing inventory found.");
        }

        Scanner sc = new Scanner(System.in);
        boolean running = true;

        while (running) {
            printMenu();
            System.out.print("Choose option: ");
            String choice = sc.nextLine().trim();

            switch (choice) {
                case "1" -> addProduct(service, sc);
                case "2" -> listProducts(service);
                case "3" -> updateProduct(service, sc);
                case "4" -> deleteProduct(service, sc);
                case "5" -> searchProducts(service, sc);
                case "6" -> saveToFile(service, dataFile);
                case "7" -> loadFromFile(service, dataFile);
                case "0" -> {
                    saveToFile(service, dataFile);
                    System.out.println("Exiting. Bye!");
                    running = false;
                }
                default -> System.out.println("Invalid choice.");
            }
            System.out.println();
        }
        sc.close();
    }

    private static void printMenu() {
        System.out.println("=== Inventory Management ===");
        System.out.println("1) Add Product");
        System.out.println("2) List Products");
        System.out.println("3) Update Product");
        System.out.println("4) Delete Product");
        System.out.println("5) Search Product");
        System.out.println("6) Save to File");
        System.out.println("7) Load from File");
        System.out.println("0) Exit");
    }

    private static void addProduct(InventoryService service, Scanner sc) {
        try {
            System.out.print("Enter Name: ");
            String name = sc.nextLine();
            System.out.print("Enter Quantity: ");
            int qty = Integer.parseInt(sc.nextLine());
            System.out.print("Enter Price: ");
            double price = Double.parseDouble(sc.nextLine());
            Product p = service.addProduct(name, qty, price);
            System.out.println("Added: " + p);
        } catch (Exception e) {
            System.out.println("Invalid input.");
        }
    }

    private static void listProducts(InventoryService service) {
        List<Product> list = service.listProducts();
        if (list.isEmpty()) {
            System.out.println("No products available.");
            return;
        }
        System.out.println("Products:");
        list.forEach(p -> System.out.println("  " + p));
    }

    private static void updateProduct(InventoryService service, Scanner sc) {
        try {
            System.out.print("Enter ID to update: ");
            int id = Integer.parseInt(sc.nextLine());
            Optional<Product> opt = service.findById(id);
            if (opt.isEmpty()) {
                System.out.println("Product not found.");
                return;
            }
            Product p = opt.get();
            System.out.println("Current: " + p);
            System.out.print("New Name (blank to keep): ");
            String name = sc.nextLine();
            System.out.print("New Quantity (blank to keep): ");
            String qtyStr = sc.nextLine();
            System.out.print("New Price (blank to keep): ");
            String priceStr = sc.nextLine();
            Integer qty = qtyStr.isBlank() ? null : Integer.parseInt(qtyStr);
            Double price = priceStr.isBlank() ? null : Double.parseDouble(priceStr);
            service.updateProduct(id, name.isBlank() ? null : name, qty, price);
            System.out.println("Updated.");
        } catch (Exception e) {
            System.out.println("Update failed.");
        }
    }

    private static void deleteProduct(InventoryService service, Scanner sc) {
        try {
            System.out.print("Enter ID to delete: ");
            int id = Integer.parseInt(sc.nextLine());
            boolean ok = service.removeProduct(id);
            System.out.println(ok ? "Deleted." : "Not found.");
        } catch (Exception e) {
            System.out.println("Invalid input.");
        }
    }

    private static void searchProducts(InventoryService service, Scanner sc) {
        System.out.print("Enter search term: ");
        String term = sc.nextLine();
        List<Product> results = service.searchByName(term);
        if (results.isEmpty()) {
            System.out.println("No matches.");
            return;
        }
        results.forEach(p -> System.out.println("  " + p));
    }

    private static void saveToFile(InventoryService service, Path file) {
        try {
            CsvPersistence.saveToCsv(file, service);
            System.out.println("Saved to " + file.toAbsolutePath());
        } catch (Exception e) {
            System.out.println("Save failed: " + e.getMessage());
        }
    }

    private static void loadFromFile(InventoryService service, Path file) {
        try {
            CsvPersistence.loadFromCsv(file, service);
            System.out.println("Loaded from " + file.toAbsolutePath());
        } catch (Exception e) {
            System.out.println("Load failed: " + e.getMessage());
        }
    }
}
