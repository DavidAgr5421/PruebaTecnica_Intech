package com.voting.repository.spec;

import com.voting.model.Voter;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public final class VoterSpecifications {

    private VoterSpecifications() {
    }

    public static Specification<Voter> withFilters(String name, String email, Boolean hasVoted) {
        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (StringUtils.hasText(name)) {
                String pattern = "%" + name.trim().toLowerCase(Locale.ROOT) + "%";
                predicates.add(cb.like(cb.lower(root.get("name")), pattern));
            }
            if (StringUtils.hasText(email)) {
                String pattern = "%" + email.trim().toLowerCase(Locale.ROOT) + "%";
                predicates.add(cb.like(cb.lower(root.get("email")), pattern));
            }
            if (hasVoted != null) {
                predicates.add(cb.equal(root.get("hasVoted"), hasVoted));
            }
            return cb.and(predicates.toArray(Predicate[]::new));
        };
    }
}
