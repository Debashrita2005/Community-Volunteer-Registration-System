package com.community.volunteer.repository.specification;

import com.community.volunteer.dto.EventSearchCriteria;
import com.community.volunteer.entity.Event;
import com.community.volunteer.entity.EventStatus;
import com.community.volunteer.entity.Registration;
import com.community.volunteer.entity.RegistrationStatus;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import jakarta.persistence.criteria.Subquery;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.util.StringUtils;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * Dynamic JPA Specifications for searching and filtering events.
 */
public final class EventSpecification {

    private EventSpecification() {
    }

    public static Specification<Event> withCriteria(EventSearchCriteria criteria) {
        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();

            if (criteria == null) {
                return cb.conjunction();
            }

            if (StringUtils.hasText(criteria.getKeyword())) {
                String pattern = "%" + criteria.getKeyword().trim().toLowerCase() + "%";
                predicates.add(cb.or(
                        cb.like(cb.lower(root.get("name")), pattern),
                        cb.like(cb.lower(root.get("description")), pattern),
                        cb.like(cb.lower(root.get("location")), pattern)
                ));
            }

            if (criteria.getCategory() != null) {
                predicates.add(cb.equal(root.get("category"), criteria.getCategory()));
            }

            if (StringUtils.hasText(criteria.getLocation())) {
                String locPattern = "%" + criteria.getLocation().trim().toLowerCase() + "%";
                predicates.add(cb.like(cb.lower(root.get("location")), locPattern));
            }

            if (criteria.getFromDate() != null) {
                predicates.add(cb.greaterThanOrEqualTo(root.get("date"), criteria.getFromDate()));
            }

            if (criteria.getToDate() != null) {
                predicates.add(cb.lessThanOrEqualTo(root.get("date"), criteria.getToDate()));
            }

            if (criteria.getStatus() != null) {
                predicates.add(cb.equal(root.get("status"), criteria.getStatus()));
            }

            if (criteria.isAvailableOnly()) {
                predicates.add(cb.equal(root.get("status"), EventStatus.UPCOMING));
                predicates.add(cb.greaterThanOrEqualTo(root.get("date"), LocalDate.now()));

                // Subquery counting PENDING or APPROVED registrations for this event
                Subquery<Long> regCountSubquery = query.subquery(Long.class);
                Root<Registration> regRoot = regCountSubquery.from(Registration.class);
                regCountSubquery.select(cb.count(regRoot));
                regCountSubquery.where(
                        cb.equal(regRoot.get("event"), root),
                        regRoot.get("status").in(RegistrationStatus.PENDING, RegistrationStatus.APPROVED)
                );

                predicates.add(cb.lessThan(regCountSubquery, root.get("maxCapacity").as(Long.class)));
            }

            return cb.and(predicates.toArray(new Predicate[0]));
        };
    }
}
