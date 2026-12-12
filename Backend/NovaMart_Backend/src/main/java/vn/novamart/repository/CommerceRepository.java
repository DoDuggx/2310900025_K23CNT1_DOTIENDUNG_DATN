package vn.novamart.repository;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.core.simple.SimpleJdbcInsert;
import org.springframework.stereotype.Repository;
import vn.novamart.dto.CommerceDtos.*;
import vn.novamart.exception.ApiException;

@Repository
public class CommerceRepository {
    private final JdbcClient sql;
    private final SimpleJdbcInsert orderInsert;
    private final SimpleJdbcInsert paymentInsert;

    public CommerceRepository(JdbcClient sql, JdbcTemplate jdbc) {
        this.sql = sql;
        orderInsert = new SimpleJdbcInsert(jdbc).withTableName("orders")
                .usingColumns("user_id", "order_code", "recipient_name", "recipient_phone", "recipient_email",
                        "shipping_address", "note", "voucher_code", "subtotal", "discount_amount", "shipping_fee",
                        "total_amount", "payment_method", "idempotency_key", "request_hash")
                .usingGeneratedKeyColumns("id");
        paymentInsert = new SimpleJdbcInsert(jdbc).withTableName("payments")
                .usingColumns("order_id", "provider", "transaction_ref", "amount")
                .usingGeneratedKeyColumns("id");
    }

    public record ProductRow(long id, String name, String sku, long price, int stockQty, boolean active) {}
    public record ExistingOrder(long id, String requestHash) {}
    public record LockedOrder(long id, long userId, OrderStatus status, String method, long total) {}
    public record SePayAttempt(long id, long orderId, String code, long amount,
                               PaymentStatus status, Instant createdAt, Long transactionId) {}

    public void lockAccount(long userId) {
        sql.sql("select id from users where id=? and enabled=true for update").param(userId).query(Long.class)
                .optional().orElseThrow(() -> ApiException.unauthorized("Phiên đăng nhập không còn hiệu lực."));
    }

    public Map<Long, ProductRow> products(Collection<Long> ids, boolean lock) {
        if (ids.isEmpty()) return Map.of();
        return sql.sql("""
                select id,name,sku,price,stock_qty,active from products where id in (:ids) order by id
                """ + (lock ? " for update" : "")).param("ids", ids)
                .query((rs, row) -> new ProductRow(rs.getLong("id"), rs.getString("name"), rs.getString("sku"),
                        rs.getLong("price"), rs.getInt("stock_qty"), rs.getBoolean("active"))).list().stream()
                .collect(Collectors.toMap(ProductRow::id, Function.identity()));
    }

    public void stock(long id, int quantityChange) {
        sql.sql("update products set stock_qty = stock_qty + ? where id = ?")
                .params(quantityChange, id).update();
    }

    public List<CartLine> cart(long userId) {
        return sql.sql("""
                select p.id,p.slug,p.name,p.sku,p.brand,p.image,p.price,p.stock_qty,p.active,i.quantity
                from carts c join cart_items i on i.cart_id=c.id join products p on p.id=i.product_id
                where c.user_id=? order by i.id
                """).param(userId).query((rs, row) -> new CartLine(rs.getString("id"), rs.getString("slug"),
                rs.getString("name"), rs.getString("sku"), rs.getString("brand"), rs.getString("image"),
                rs.getLong("price"), rs.getInt("stock_qty"), rs.getBoolean("active"), rs.getInt("quantity"))).list();
    }

    public void saveCartItem(long userId, long productId, int quantity) {
        sql.sql("insert into carts(user_id) values (?) on duplicate key update updated_at=current_timestamp(6)")
                .param(userId).update();
        sql.sql("""
                insert into cart_items(cart_id,product_id,quantity) select id,?,? from carts where user_id=?
                on duplicate key update quantity=?
                """).params(productId, quantity, userId, quantity).update();
    }

    public void removeCartItem(long userId, long productId) {
        sql.sql("""
                delete i from cart_items i join carts c on c.id=i.cart_id where c.user_id=? and i.product_id=?
                """).params(userId, productId).update();
    }

    public void consumeCart(long userId, long productId, int quantity) {
        sql.sql("""
                delete i from cart_items i join carts c on c.id=i.cart_id
                where c.user_id=? and i.product_id=? and i.quantity<=?
                """).params(userId, productId, quantity).update();
        sql.sql("""
                update cart_items i join carts c on c.id=i.cart_id set i.quantity=i.quantity-?
                where c.user_id=? and i.product_id=?
                """).params(quantity, userId, productId).update();
    }

    public ExistingOrder existing(long userId, String key) {
        return sql.sql("select id,request_hash from orders where user_id=? and idempotency_key=?")
                .params(userId, key).query((rs, row) -> new ExistingOrder(rs.getLong("id"), rs.getString("request_hash")))
                .optional().orElse(null);
    }

    public long insertOrder(Map<String, ?> fields) {
        return orderInsert.executeAndReturnKey(fields).longValue();
    }

    public void insertLine(long orderId, OrderLine item) {
        sql.sql("insert into order_items(order_id,product_id,product_name,product_sku,unit_price,quantity) values (?,?,?,?,?,?)")
                .params(orderId, Long.valueOf(item.productId()), item.name(), item.sku(), item.unitPrice(), item.quantity()).update();
    }

    public LockedOrder lockOrder(long id) {
        return sql.sql("select id,user_id,status,payment_method,total_amount from orders where id=? for update")
                .param(id).query((rs, row) -> new LockedOrder(rs.getLong("id"), rs.getLong("user_id"),
                        OrderStatus.valueOf(rs.getString("status")), rs.getString("payment_method"), rs.getLong("total_amount")))
                .optional().orElseThrow(CommerceRepository::orderNotFound);
    }

    public void orderStatus(long id, OrderStatus status) {
        sql.sql("update orders set status=? where id=?").params(status.name(), id).update();
    }

    public List<OrderLine> orderLines(long id) {
        return sql.sql("select product_id,product_name,product_sku,unit_price,quantity from order_items where order_id=? order by id")
                .param(id).query((rs, row) -> new OrderLine(rs.getString("product_id"), rs.getString("product_name"),
                        rs.getString("product_sku"), rs.getLong("unit_price"), rs.getInt("quantity"))).list();
    }

    public static ApiException orderNotFound() {
        return ApiException.notFound("Không tìm thấy đơn hàng.");
    }

    private static final String WITH_PAYMENT = """
            select o.*, (
                select p.status from payments p where p.order_id=o.id order by p.id desc limit 1
            ) as payment_status from orders o
            """;

    public OrderDetails details(long id, Long owner, boolean simulationEnabled) {
        return sql.sql(WITH_PAYMENT + " where o.id=:id and (:owner is null or o.user_id=:owner)")
                .param("id", id).param("owner", owner).query((rs, row) -> new OrderDetails(
                        rs.getString("id"), rs.getString("order_code"), OrderStatus.valueOf(rs.getString("status")),
                        rs.getString("payment_method"), paymentStatus(rs), rs.getLong("subtotal"),
                        rs.getLong("discount_amount"), rs.getLong("shipping_fee"), rs.getLong("total_amount"),
                        rs.getString("voucher_code"), instant(rs, "created_at"), rs.getString("recipient_name"),
                        rs.getString("recipient_phone"), rs.getString("recipient_email"), rs.getString("shipping_address"),
                        rs.getString("note"), orderLines(id), payments(id), simulationEnabled))
                .optional().orElseThrow(CommerceRepository::orderNotFound);
    }

    public OrderPage orders(Long userId, String keyword, OrderStatus status, int page, int size) {
        String where = " where (:userId is null or o.user_id=:userId)"
                + " and (:keyword is null or locate(:keyword, o.order_code)>0)"
                + " and (:state is null or o.status=:state)";
        String state = status == null ? null : status.name();
        long count = sql.sql("select count(*) from orders o" + where)
                .param("userId", userId).param("keyword", keyword).param("state", state)
                .query(Long.class).single();
        var rows = sql.sql(WITH_PAYMENT + where + " order by o.created_at desc,o.id desc limit :size offset :offset")
                .param("userId", userId).param("keyword", keyword).param("state", state)
                .param("size", size).param("offset", (long) page * size)
                .query((rs, row) -> new OrderSummary(rs.getString("id"), rs.getString("order_code"),
                        OrderStatus.valueOf(rs.getString("status")), rs.getString("payment_method"),
                        paymentStatus(rs), rs.getLong("total_amount"), instant(rs, "created_at"))).list();
        return new OrderPage(rows, count, page, size);
    }

    public AdminStats stats() {
        return sql.sql("""
                select count(*) total_orders,
                    coalesce(sum(status='PENDING'),0) pending_orders,
                    coalesce(sum(status='COMPLETED'),0) completed_orders,
                    coalesce(sum(case when status='COMPLETED' then total_amount else 0 end),0) completed_revenue
                from orders
                """).query((rs, row) -> new AdminStats(rs.getLong("total_orders"), rs.getLong("pending_orders"),
                rs.getLong("completed_orders"), rs.getLong("completed_revenue"))).single();
    }

    public long insertPayment(long orderId, String provider, String reference, long amount) {
        return paymentInsert.executeAndReturnKey(Map.of("order_id", orderId, "provider", provider,
                "transaction_ref", reference, "amount", amount)).longValue();
    }

    public List<Payment> payments(long orderId) {
        return sql.sql("select id,provider,amount,status,created_at from payments where order_id=? order by id desc")
                .param(orderId).query(PAYMENT).list();
    }

    public long paymentOrderId(long paymentId) {
        return sql.sql("select order_id from payments where id=?").param(paymentId).query(Long.class).optional()
                .orElseThrow(() -> ApiException.notFound("Không tìm thấy giao dịch."));
    }

    private static final String SEPAY_ATTEMPTS = """
            select id, order_id, transaction_ref, amount, status, created_at, sepay_transaction_id
            from payments where provider='SEPAY_TEST' and
            """;

    public SePayAttempt latestSePay(long orderId) {
        return sql.sql(SEPAY_ATTEMPTS + "order_id=? order by id desc limit 1")
                .param(orderId).query(SEPAY_ATTEMPT).optional().orElse(null);
    }

    public SePayAttempt sePayByCode(String code) {
        return sql.sql(SEPAY_ATTEMPTS + "transaction_ref=?")
                .param(code).query(SEPAY_ATTEMPT).optional().orElse(null);
    }

    public void confirmSePay(long paymentId, long transactionId) {
        sql.sql("""
                update payments set status='PAID', sepay_transaction_id=?, paid_at=current_timestamp(6)
                where id=? and provider='SEPAY_TEST' and status='PENDING'
                """).params(transactionId, paymentId).update();
    }

    private static final RowMapper<SePayAttempt> SEPAY_ATTEMPT = (rs, row) -> new SePayAttempt(
            rs.getLong("id"), rs.getLong("order_id"), rs.getString("transaction_ref"),
            rs.getLong("amount"), PaymentStatus.valueOf(rs.getString("status")), instant(rs, "created_at"),
            rs.getObject("sepay_transaction_id", Long.class));

    public void paymentStatus(long paymentId, PaymentStatus status) {
        sql.sql("""
                update payments set status=?, paid_at=case when ?='PAID' then current_timestamp(6) else paid_at end
                where id=?
                """).params(status.name(), status.name(), paymentId).update();
    }

    private static final RowMapper<Payment> PAYMENT = (rs, row) -> new Payment(rs.getString("id"),
            rs.getString("provider"), rs.getLong("amount"), PaymentStatus.valueOf(rs.getString("status")),
            instant(rs, "created_at"));

    private static Instant instant(ResultSet rs, String column) throws SQLException {
        return rs.getTimestamp(column).toInstant();
    }

    private static PaymentStatus paymentStatus(ResultSet rs) throws SQLException {
        String value = rs.getString("payment_status");
        if (value != null) return PaymentStatus.valueOf(value);
        return OrderStatus.CANCELLED.name().equals(rs.getString("status")) ? PaymentStatus.EXPIRED : PaymentStatus.PENDING;
    }
}
