package mediacms.common;

import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

import java.util.Set;
import java.util.TreeSet;

/**
 * Разрешает сортировку только по перечисленным полям. Без этого ?sort= принимал бы любое свойство
 * класса, включая вложенные (createdBy.passwordHash) и не хранящиеся в базе (type) - последнее давало 500.
 */
public final class SortGuard {

    private SortGuard() {
    }

    public static Pageable allowOnly(Pageable pageable, Set<String> allowed) {
        for (Sort.Order order : pageable.getSort()) {
            if (!allowed.contains(order.getProperty())) {
                throw new BadRequestException("Сортировать можно только по полям: "
                        + String.join(", ", new TreeSet<>(allowed)));
            }
        }
        return pageable;
    }
}
