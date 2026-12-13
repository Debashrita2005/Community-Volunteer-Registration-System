package com.bcet.club.repository.specification;

import com.bcet.club.dto.EventSearchCriteria;
import com.bcet.club.entity.*;
import jakarta.persistence.criteria.Join;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import jakarta.persistence.criteria.Subquery;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.util.StringUtils;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Dynamic JPA Criteria Specifications for BCET club and event discovery.
 */
public final class EventSpecification {

    private EventSpecification() {
    }

    public static Specification<Event> withPublicCriteria(EventSearchCriteria criteria) {
        return buildSpec(criteria, true);
    }

    public static Specification<Event> forClubEventsPage(Long clubId, EventSearchCriteria criteria) {
        EventSearchCriteria scoped = criteria != null ? criteria : new EventSearchCriteria();
        scoped.setClubId(clubId);
        return buildSpec(scoped, true);
    }

    private static Specification<Event> buildSpec(EventSearchCriteria criteria, boolean excludeCancelled) {
        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            Join<Event, Club> clubJoin = root.join("club");

            predicates.add(cb.isTrue(clubJoin.get("active")));
            if (excludeCancelled) {
                predicates.add(cb.notEqual(root.get("status"), EventStatus.CANCELLED));
            }

            if (criteria != null) {
                if (StringUtils.hasText(criteria.getKeyword())) {
                    String pattern = "%" + criteria.getKeyword().trim().toLowerCase() + "%";
                    predicates.add(cb.or(
                            cb.like(cb.lower(root.get("title")), pattern),
                            cb.like(cb.lower(cb.coalesce(root.get("description"), "")), pattern),
                            cb.like(cb.lower(root.get("venue")), pattern),
                            cb.like(cb.lower(clubJoin.get("name")), pattern)
                    ));
                }

                if (StringUtils.hasText(criteria.getLocation())) {
                    String locPattern = "%" + criteria.getLocation().trim().toLowerCase() + "%";
                    predicates.add(cb.like(cb.lower(root.get("venue")), locPattern));
                }

                if (criteria.getClubId() != null) {
                    predicates.add(cb.equal(clubJoin.get("id"), criteria.getClubId()));
                }

                if (criteria.getCategory() != null) {
                    predicates.add(cb.equal(root.get("category"), criteria.getCategory()));
                }

                if (criteria.getFilterDate() != null) {
                    predicates.add(cb.lessThanOrEqualTo(root.get("dateFrom"), criteria.getFilterDate()));
                    predicates.add(cb.greaterThanOrEqualTo(root.get("dateTo"), criteria.getFilterDate()));
                }

                if (criteria.getFromDate() != null) {
                    predicates.add(cb.greaterThanOrEqualTo(root.get("dateTo"), criteria.getFromDate()));
                }

                if (criteria.getToDate() != null) {
                    predicates.add(cb.lessThanOrEqualTo(root.get("dateFrom"), criteria.getToDate()));
                }

                if (criteria.isAvailableOnly()) {
                    predicates.add(cb.equal(root.get("status"), EventStatus.UPCOMING));
                    predicates.add(cb.greaterThanOrEqualTo(root.get("dateTo"), LocalDate.now()));
                    predicates.add(cb.greaterThanOrEqualTo(root.get("registrationDeadline"), LocalDateTime.now()));

                    Subquery<Long> countSubquery = query.subquery(Long.class);
                    Root<Registration> regRoot = countSubquery.from(Registration.class);
                    countSubquery.select(cb.count(regRoot));
                    countSubquery.where(
                            cb.equal(regRoot.get("event"), root),
                            regRoot.get("status").in(RegistrationStatus.PENDING, RegistrationStatus.APPROVED)
                    );
                    predicates.add(cb.lessThan(countSubquery, root.get("maxCapacity").as(Long.class)));
                }
            }

            return cb.and(predicates.toArray(new Predicate[0]));
        };
    }
}
