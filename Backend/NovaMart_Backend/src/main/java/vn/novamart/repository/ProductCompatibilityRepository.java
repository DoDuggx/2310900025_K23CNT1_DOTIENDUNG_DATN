package vn.novamart.repository;

import java.sql.SQLException;
import java.util.List;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;
import vn.novamart.dto.AiChatDtos.Accessory;
import vn.novamart.dto.AiChatDtos.SpecEvidence;

@Repository
public class ProductCompatibilityRepository {
    private final JdbcClient jdbc;
    private final ObjectMapper mapper;

    public ProductCompatibilityRepository(JdbcClient jdbc, ObjectMapper mapper) {
        this.jdbc = jdbc;
        this.mapper = mapper;
    }

    public List<Relation> forDevice(long deviceId) {
        return jdbc.sql("""
                SELECT accessory_product_id, accessory_kind, compatibility_status, reason, conditions, evidence
                FROM product_compatibility
                WHERE device_product_id = :deviceId
                ORDER BY accessory_product_id
                """).param("deviceId", deviceId).query((rs, index) -> {
            try {
                return new Relation(rs.getString("accessory_kind"),
                        new Accessory(Long.toString(deviceId), rs.getString("accessory_product_id"),
                                rs.getString("compatibility_status"), rs.getString("reason"),
                                mapper.readValue(rs.getString("conditions"), new TypeReference<List<String>>() {}),
                                mapper.readValue(rs.getString("evidence"), new TypeReference<List<SpecEvidence>>() {})));
            } catch (JsonProcessingException exception) {
                throw new SQLException("Invalid compatibility metadata", exception);
            }
        }).list();
    }

    public record Relation(String kind, Accessory result) {}
}
