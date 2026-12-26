package com.foliopro.api.etf;

import org.springframework.stereotype.Component;

/** The two additions that the ETF page and the CSV import share: a new group, and an ETF at the end of a group. */
@Component
class EtfCatalogWriter {
    private final EtfCategoryRepository categories;
    private final EtfMemberRepository members;

    EtfCatalogWriter(EtfCategoryRepository categories, EtfMemberRepository members) {
        this.categories = categories;
        this.members = members;
    }

    EtfCategoryEntity createCategory(String market, String kind, String name, String description) {
        return categories.save(new EtfCategoryEntity(market, kind, name, description,
                categories.findMaxSortOrder(market, kind) + 1));
    }

    void addToCategory(EtfCategoryEntity category, EtfEntity etf) {
        if (members.findByCategoryIdAndEtfId(category.getId(), etf.getId()).isEmpty()) {
            members.save(new EtfMemberEntity(category.getId(), etf.getId(), members.findMaxSortOrder(category.getId()) + 1));
        }
    }
}
