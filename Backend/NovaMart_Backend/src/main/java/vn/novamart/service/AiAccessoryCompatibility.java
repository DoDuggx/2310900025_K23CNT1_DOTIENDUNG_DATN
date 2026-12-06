package vn.novamart.service;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.novamart.dto.AiChatDtos.Accessory;
import vn.novamart.dto.ProductResponse;
import vn.novamart.repository.ProductCompatibilityRepository;
import vn.novamart.repository.ProductCompatibilityRepository.Relation;

@Service
@Transactional(readOnly = true)
public class AiAccessoryCompatibility {
    private final ProductCompatibilityRepository repository;
    private final AiCatalogSearch catalog;

    public AiAccessoryCompatibility(ProductCompatibilityRepository repository, AiCatalogSearch catalog) {
        this.repository = repository;
        this.catalog = catalog;
    }

    public Options options(String deviceId, String accessoryId, Set<String> kinds, Long budget, int limit) {
        var relations = repository.forDevice(Long.parseLong(deviceId));
        var ids = new java.util.LinkedHashSet<Long>();
        ids.add(Long.parseLong(deviceId));
        if (accessoryId != null) ids.add(Long.parseLong(accessoryId));
        relations.forEach(row -> ids.add(Long.parseLong(row.result().accessoryProductId())));
        var active = catalog.current(List.copyOf(ids));
        ProductResponse device = safe(active.get(deviceId));
        if (device == null || !AiComparisonFacts.device(device)) return new Options(null, List.of(), null, null);
        ProductResponse explicit = accessoryId == null ? null : safe(active.get(accessoryId));
        var check = explicit == null ? null : relations.stream()
                .filter(row -> row.result().accessoryProductId().equals(accessoryId)).findFirst().map(Relation::result)
                .orElseGet(() -> new Accessory(deviceId, accessoryId, "unknown",
                        "Chưa đủ căn cứ xác minh cho đúng cặp sản phẩm này.", List.of(), List.of()));
        var eligible = relations.stream()
                .filter(row -> accessoryId == null || accessoryId.equals(row.result().accessoryProductId()))
                .filter(row -> kinds.isEmpty() || kinds.contains(row.kind()))
                .filter(row -> supported(row.result()))
                .map(row -> new Option(safe(active.get(row.result().accessoryProductId())), row))
                .filter(option -> option.product() != null && option.product().stockQty() > 0
                        && AiCatalogSearch.withinBudget(option.product(), budget))
                .sorted(Comparator.comparingLong((Option option) -> option.product().price()).thenComparing(option -> option.product().id()))
                .limit(limit).toList();
        return new Options(device, eligible, explicit, check);
    }

    static boolean supported(Accessory result) {
        return !result.evidence().isEmpty() && ("compatible".equals(result.compatibilityStatus())
                || ("conditional".equals(result.compatibilityStatus()) && result.conditions().stream().anyMatch(s -> !s.isBlank())));
    }

    static ProductResponse safe(ProductResponse product) {
        return product != null && product.active() && !AiInputPolicy.blocked(product.name()) ? product : null;
    }

    public record Option(ProductResponse product, Relation relation) {
        Map<String, Object> forProvider() {
            var result = relation.result();
            return Map.of("id", product.id(), "name", product.name(), "kind", relation.kind(), "price", product.price(),
                    "status", result.compatibilityStatus(), "conditions", result.conditions());
        }
    }

    public record Options(ProductResponse device, List<Option> eligible, ProductResponse explicit, Accessory check) {}
}
