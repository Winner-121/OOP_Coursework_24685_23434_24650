package crepe.persistence;

import crepe.exception.PersistenceException;
import crepe.order.IngredientLine;
import crepe.order.Order;
import crepe.order.OrderItem;
import crepe.order.OrderStatus;
import crepe.payment.Payment;
import crepe.payment.PaymentMethodType;
import crepe.payment.PaymentStatus;
import crepe.product.IngredientRole;
import crepe.product.CrepeCategory;
import crepe.product.CrepeType;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** Stores orders in a JSON file. */
public class JsonOrderRepository implements OrderRepository {
    private static final DateTimeFormatter TS_FILE_FORMAT = DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss");
    private final Path file;

    public JsonOrderRepository(Path file) {
        if (file == null) {
            throw new IllegalArgumentException("Repository file path cannot be null.");
        }
        this.file = file;
    }

    @Override
    public synchronized void save(Order order) {
        if (order == null) {
            throw new IllegalArgumentException("Order cannot be null.");
        }
        List<Order> existing = new ArrayList<>(findAll());
        boolean replaced = false;
        for (int i = 0; i < existing.size(); i++) {
            if (existing.get(i).getOrderId().equals(order.getOrderId())) {
                existing.set(i, order);
                replaced = true;
                break;
            }
        }
        if (!replaced) {
            existing.add(order);
        }
        writeAtomically(existing);
    }

    @Override
    public synchronized List<Order> findAll() {
        if (!Files.exists(file)) {
            return List.of();
        }
        String raw;
        try {
            raw = Files.readString(file, StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new PersistenceException("Failed to read orders file: " + file, e);
        }
        if (raw.isBlank()) {
            return List.of();
        }
        try {
            Object parsed = new JsonParser(raw).parse();
            if (!(parsed instanceof List<?> list)) {
                throw new IllegalArgumentException("Root JSON value must be an array.");
            }
            List<Order> orders = new ArrayList<>(list.size());
            for (Object entry : list) {
                orders.add(deserializeOrder(asMap(entry)));
            }
            return orders;
        } catch (RuntimeException | StackOverflowError e) {
            // Too deeply nested JSON overflows the stack.
            preserveCorruptFile();
            throw new PersistenceException("Corrupted orders JSON file preserved; starting fresh.", e);
        }
    }

    @Override
    public synchronized Optional<Order> findById(String id) {
        if (id == null || id.isBlank()) {
            return Optional.empty();
        }
        for (Order order : findAll()) {
            if (order.getOrderId().equals(id)) {
                return Optional.of(order);
            }
        }
        return Optional.empty();
    }

    private void writeAtomically(List<Order> orders) {
        try {
            Path parent = file.toAbsolutePath().getParent();
            if (parent != null) {
                Files.createDirectories(parent);
            }
            String json = serializeOrders(orders);
            Path temp = Files.createTempFile(
                    parent != null ? parent : Path.of("."),
                    file.getFileName().toString() + ".",
                    ".tmp"
            );
            try {
                Files.writeString(temp, json, StandardCharsets.UTF_8);
                try {
                    Files.move(temp, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
                } catch (AtomicMoveNotSupportedException e) {
                    Files.move(temp, file, StandardCopyOption.REPLACE_EXISTING);
                }
            } finally {
                Files.deleteIfExists(temp);
            }
        } catch (IOException e) {
            throw new PersistenceException("Failed to write orders file: " + file, e);
        }
    }

    private void preserveCorruptFile() {
        try {
            if (Files.exists(file)) {
                String suffix = ".corrupt." + LocalDateTime.now().format(TS_FILE_FORMAT);
                Path backup = file.resolveSibling(file.getFileName().toString() + suffix);
                Files.move(file, backup, StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException e) {
            throw new PersistenceException("Failed to preserve corrupted orders file: " + file, e);
        }
    }

    // Writing

    private static String serializeOrders(List<Order> orders) {
        StringBuilder sb = new StringBuilder();
        sb.append("[\n");
        for (int i = 0; i < orders.size(); i++) {
            appendOrder(sb, orders.get(i), "  ");
            if (i + 1 < orders.size()) {
                sb.append(',');
            }
            sb.append('\n');
        }
        sb.append("]\n");
        return sb.toString();
    }

    private static void appendOrder(StringBuilder sb, Order o, String indent) {
        String child = indent + "  ";
        sb.append(indent).append("{\n");
        appendStrField(sb, child, "orderId", o.getOrderId(), true);
        appendStrField(sb, child, "createdAt", o.getCreatedAt().toString(), true);
        appendIntField(sb, child, "discount", o.getDiscount(), true);
        appendStrField(sb, child, "paymentMethod", o.getPaymentMethod().name(), true);
        appendStrField(sb, child, "status", o.getStatus().name(), true);
        appendStrField(sb, child, "paymentStatus", o.getPaymentStatus().name(), true);

        sb.append(child).append("\"items\": [\n");
        List<OrderItem> items = o.getItems();
        for (int i = 0; i < items.size(); i++) {
            appendOrderItem(sb, items.get(i), child + "  ");
            if (i + 1 < items.size()) {
                sb.append(',');
            }
            sb.append('\n');
        }
        sb.append(child).append("],\n");

        sb.append(child).append("\"payments\": [\n");
        List<Payment> payments = o.getPayments();
        for (int i = 0; i < payments.size(); i++) {
            appendPayment(sb, payments.get(i), child + "  ");
            if (i + 1 < payments.size()) {
                sb.append(',');
            }
            sb.append('\n');
        }
        sb.append(child).append("]\n");
        sb.append(indent).append("}");
    }

    private static void appendOrderItem(StringBuilder sb, OrderItem item, String indent) {
        String child = indent + "  ";
        sb.append(indent).append("{\n");
        appendStrField(sb, child, "crepeName", item.getCrepeName(), true);
        appendStrField(sb, child, "category", item.getCategory().name(), true);
        appendStrField(sb, child, "type", item.getType().name(), true);
        appendNullableStrField(sb, child, "recipeId", item.getRecipeId(), true);
        appendIntField(sb, child, "basePrice", item.getBasePrice(), true);

        sb.append(child).append("\"removedOptionalIds\": [");
        List<String> removed = item.getRemovedOptionalIds();
        for (int i = 0; i < removed.size(); i++) {
            if (i > 0) sb.append(", ");
            appendQuoted(sb, removed.get(i));
        }
        sb.append("],\n");

        sb.append(child).append("\"lines\": [\n");
        List<IngredientLine> lines = item.getLines();
        for (int i = 0; i < lines.size(); i++) {
            appendLine(sb, lines.get(i), child + "  ");
            if (i + 1 < lines.size()) {
                sb.append(',');
            }
            sb.append('\n');
        }
        sb.append(child).append("]\n");
        sb.append(indent).append("}");
    }

    private static void appendLine(StringBuilder sb, IngredientLine line, String indent) {
        sb.append(indent).append("{")
          .append("\"ingredientId\": ");
        appendQuoted(sb, line.getIngredientId());
        sb.append(", \"ingredientName\": ");
        appendQuoted(sb, line.getIngredientName());
        sb.append(", \"role\": ");
        appendQuoted(sb, line.getRole().name());
        sb.append(", \"quantity\": ").append(line.getQuantity())
          .append(", \"unit\": ");
        appendQuoted(sb, line.getUnit());
        sb.append(", \"price\": ").append(line.getPrice())
          .append("}");
    }

    private static void appendPayment(StringBuilder sb, Payment p, String indent) {
        sb.append(indent).append("{")
          .append("\"amount\": ").append(p.getAmount())
          .append(", \"methodType\": ");
        appendQuoted(sb, p.getMethodType().name());
        sb.append(", \"outcome\": ");
        appendQuoted(sb, p.getOutcome().name());
        sb.append(", \"timestamp\": ");
        appendQuoted(sb, p.getTimestamp().toString());
        sb.append("}");
    }

    private static void appendStrField(StringBuilder sb, String indent, String key, String val, boolean comma) {
        sb.append(indent);
        appendQuoted(sb, key);
        sb.append(": ");
        appendQuoted(sb, val);
        if (comma) sb.append(',');
        sb.append('\n');
    }

    private static void appendNullableStrField(StringBuilder sb, String indent, String key, String val, boolean comma) {
        sb.append(indent);
        appendQuoted(sb, key);
        sb.append(": ");
        if (val == null) {
            sb.append("null");
        } else {
            appendQuoted(sb, val);
        }
        if (comma) sb.append(',');
        sb.append('\n');
    }

    private static void appendIntField(StringBuilder sb, String indent, String key, int val, boolean comma) {
        sb.append(indent);
        appendQuoted(sb, key);
        sb.append(": ").append(val);
        if (comma) sb.append(',');
        sb.append('\n');
    }

    private static void appendQuoted(StringBuilder sb, String s) {
        sb.append('"');
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            switch (c) {
                case '"' -> sb.append("\\\"");
                case '\\' -> sb.append("\\\\");
                case '\b' -> sb.append("\\b");
                case '\f' -> sb.append("\\f");
                case '\n' -> sb.append("\\n");
                case '\r' -> sb.append("\\r");
                case '\t' -> sb.append("\\t");
                default -> {
                    if (c < 0x20) {
                        sb.append(String.format("\\u%04x", (int) c));
                    } else {
                        sb.append(c);
                    }
                }
            }
        }
        sb.append('"');
    }

    // Reading

    private static Order deserializeOrder(Map<String, Object> m) {
        String orderId = requireString(m, "orderId");
        LocalDateTime createdAt = LocalDateTime.parse(requireString(m, "createdAt"));
        int discount = requireInt(m, "discount");
        PaymentMethodType method = PaymentMethodType.valueOf(requireString(m, "paymentMethod"));
        OrderStatus status = OrderStatus.valueOf(requireString(m, "status"));
        PaymentStatus paymentStatus = PaymentStatus.valueOf(requireString(m, "paymentStatus"));

        List<OrderItem> items = new ArrayList<>();
        for (Object itemObj : requireList(m, "items")) {
            items.add(deserializeOrderItem(asMap(itemObj)));
        }

        List<Payment> payments = new ArrayList<>();
        for (Object payObj : requireList(m, "payments")) {
            payments.add(deserializePayment(asMap(payObj)));
        }

        return new Order(orderId, createdAt, items, discount, method, status, paymentStatus, payments);
    }

    private static OrderItem deserializeOrderItem(Map<String, Object> m) {
        String name = requireString(m, "crepeName");
        CrepeCategory category = CrepeCategory.valueOf(requireString(m, "category"));
        CrepeType type = CrepeType.valueOf(requireString(m, "type"));
        String recipeId = optionalString(m, "recipeId");
        int basePrice = requireInt(m, "basePrice");

        List<String> removedIds = new ArrayList<>();
        for (Object idObj : requireList(m, "removedOptionalIds")) {
            if (!(idObj instanceof String s)) {
                throw new IllegalArgumentException("Expected string in removedOptionalIds.");
            }
            removedIds.add(s);
        }

        List<IngredientLine> lines = new ArrayList<>();
        for (Object lineObj : requireList(m, "lines")) {
            Map<String, Object> lm = asMap(lineObj);
            lines.add(new IngredientLine(
                    requireString(lm, "ingredientId"),
                    requireString(lm, "ingredientName"),
                    IngredientRole.valueOf(requireString(lm, "role")),
                    requireInt(lm, "quantity"),
                    requireString(lm, "unit"),
                    requireInt(lm, "price")
            ));
        }

        return new OrderItem(name, category, type, recipeId, basePrice, removedIds, lines);
    }

    private static Payment deserializePayment(Map<String, Object> m) {
        return new Payment(
                requireInt(m, "amount"),
                PaymentMethodType.valueOf(requireString(m, "methodType")),
                PaymentStatus.valueOf(requireString(m, "outcome")),
                LocalDateTime.parse(requireString(m, "timestamp"))
        );
    }

    @SuppressWarnings("unchecked")
    private static Map<String, Object> asMap(Object o) {
        if (!(o instanceof Map<?, ?> map)) {
            throw new IllegalArgumentException("Expected JSON object.");
        }
        return (Map<String, Object>) map;
    }

    private static List<?> requireList(Map<String, Object> m, String key) {
        Object val = m.get(key);
        if (!(val instanceof List<?> list)) {
            throw new IllegalArgumentException("Missing or invalid array field: " + key);
        }
        return list;
    }

    private static String requireString(Map<String, Object> m, String key) {
        Object val = m.get(key);
        if (!(val instanceof String s)) {
            throw new IllegalArgumentException("Missing or invalid string field: " + key);
        }
        return s;
    }

    private static String optionalString(Map<String, Object> m, String key) {
        Object val = m.get(key);
        if (val == null) {
            return null;
        }
        if (!(val instanceof String s)) {
            throw new IllegalArgumentException("Invalid nullable string field: " + key);
        }
        return s;
    }

    private static int requireInt(Map<String, Object> m, String key) {
        Object val = m.get(key);
        if (!(val instanceof Number num)) {
            throw new IllegalArgumentException("Missing or invalid integer field: " + key);
        }
        return num.intValue();
    }

    // JSON parser

    private static final class JsonParser {
        private final String input;
        private int pos;

        JsonParser(String input) {
            this.input = input;
        }

        Object parse() {
            skipWhitespace();
            Object value = parseValue();
            skipWhitespace();
            if (pos < input.length()) {
                throw new IllegalArgumentException("Unexpected trailing JSON content at position " + pos);
            }
            return value;
        }

        private Object parseValue() {
            skipWhitespace();
            if (pos >= input.length()) {
                throw new IllegalArgumentException("Unexpected end of JSON.");
            }
            char c = input.charAt(pos);
            return switch (c) {
                case '{' -> parseObject();
                case '[' -> parseArray();
                case '"' -> parseString();
                case 't', 'f' -> parseBoolean();
                case 'n' -> parseNull();
                default -> {
                    if (c == '-' || (c >= '0' && c <= '9')) {
                        yield parseNumber();
                    }
                    throw new IllegalArgumentException("Unexpected character '" + c + "' at position " + pos);
                }
            };
        }

        private Map<String, Object> parseObject() {
            expect('{');
            Map<String, Object> map = new LinkedHashMap<>();
            skipWhitespace();
            if (peek('}')) {
                pos++;
                return map;
            }
            while (true) {
                skipWhitespace();
                String key = parseString();
                skipWhitespace();
                expect(':');
                Object val = parseValue();
                map.put(key, val);
                skipWhitespace();
                if (peek('}')) {
                    pos++;
                    return map;
                }
                expect(',');
            }
        }

        private List<Object> parseArray() {
            expect('[');
            List<Object> list = new ArrayList<>();
            skipWhitespace();
            if (peek(']')) {
                pos++;
                return list;
            }
            while (true) {
                list.add(parseValue());
                skipWhitespace();
                if (peek(']')) {
                    pos++;
                    return list;
                }
                expect(',');
            }
        }

        private String parseString() {
            expect('"');
            StringBuilder sb = new StringBuilder();
            while (pos < input.length()) {
                char c = input.charAt(pos++);
                if (c == '"') {
                    return sb.toString();
                }
                if (c == '\\') {
                    if (pos >= input.length()) {
                        throw new IllegalArgumentException("Unterminated escape sequence.");
                    }
                    char esc = input.charAt(pos++);
                    switch (esc) {
                        case '"', '\\', '/' -> sb.append(esc);
                        case 'b' -> sb.append('\b');
                        case 'f' -> sb.append('\f');
                        case 'n' -> sb.append('\n');
                        case 'r' -> sb.append('\r');
                        case 't' -> sb.append('\t');
                        case 'u' -> {
                            if (pos + 4 > input.length()) {
                                throw new IllegalArgumentException("Invalid unicode escape.");
                            }
                            int code = Integer.parseInt(input.substring(pos, pos + 4), 16);
                            sb.append((char) code);
                            pos += 4;
                        }
                        default -> throw new IllegalArgumentException("Invalid escape: \\" + esc);
                    }
                } else {
                    sb.append(c);
                }
            }
            throw new IllegalArgumentException("Unterminated JSON string.");
        }

        private Number parseNumber() {
            int start = pos;
            if (input.charAt(pos) == '-') pos++;
            while (pos < input.length() && Character.isDigit(input.charAt(pos))) pos++;
            boolean isFloat = false;
            if (pos < input.length() && input.charAt(pos) == '.') {
                isFloat = true;
                pos++;
                while (pos < input.length() && Character.isDigit(input.charAt(pos))) pos++;
            }
            if (pos < input.length() && (input.charAt(pos) == 'e' || input.charAt(pos) == 'E')) {
                isFloat = true;
                pos++;
                if (pos < input.length() && (input.charAt(pos) == '+' || input.charAt(pos) == '-')) pos++;
                while (pos < input.length() && Character.isDigit(input.charAt(pos))) pos++;
            }
            String numStr = input.substring(start, pos);
            return isFloat ? Double.parseDouble(numStr) : Long.parseLong(numStr);
        }

        private Boolean parseBoolean() {
            if (input.startsWith("true", pos)) {
                pos += 4;
                return Boolean.TRUE;
            }
            if (input.startsWith("false", pos)) {
                pos += 5;
                return Boolean.FALSE;
            }
            throw new IllegalArgumentException("Invalid boolean at position " + pos);
        }

        private Object parseNull() {
            if (input.startsWith("null", pos)) {
                pos += 4;
                return null;
            }
            throw new IllegalArgumentException("Invalid null at position " + pos);
        }

        private void skipWhitespace() {
            while (pos < input.length() && Character.isWhitespace(input.charAt(pos))) {
                pos++;
            }
        }

        private boolean peek(char expected) {
            return pos < input.length() && input.charAt(pos) == expected;
        }

        private void expect(char expected) {
            if (pos >= input.length() || input.charAt(pos) != expected) {
                throw new IllegalArgumentException("Expected '" + expected + "' at position " + pos);
            }
            pos++;
        }
    }
}
