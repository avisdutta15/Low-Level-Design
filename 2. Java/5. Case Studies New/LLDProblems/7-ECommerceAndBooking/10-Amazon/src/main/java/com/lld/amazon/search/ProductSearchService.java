package com.lld.amazon.search;

import com.lld.amazon.entities.Product;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

public class ProductSearchService {
    public List<Product> search(Collection<Product> catalog, SearchCriteria criteria) {
        List<Product> result = new ArrayList<>();
        for (Product p : catalog) {
            if (criteria.getName() != null &&
                !p.getName().toLowerCase().contains(criteria.getName().toLowerCase())) continue;
            if (criteria.getCategory() != null &&
                !p.getCategory().equalsIgnoreCase(criteria.getCategory())) continue;
            if (criteria.getMinPrice() != null && p.getPrice() < criteria.getMinPrice()) continue;
            if (criteria.getMaxPrice() != null && p.getPrice() > criteria.getMaxPrice()) continue;
            if (criteria.getMinRating() != null && p.getRating() < criteria.getMinRating()) continue;
            result.add(p);
        }
        return result;
    }
}
