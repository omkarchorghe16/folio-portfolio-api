package com.foliopro.api.model;

import jakarta.persistence.*;

/** An ETF in a group, and its place there (1 is the top). */
@Entity
@Table(name = "etf_category_members")
public class EtfMemberEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "category_id", nullable = false)
    private Long categoryId;

    @Column(name = "etf_id", nullable = false)
    private Long etfId;

    @Column(name = "sort_order", nullable = false)
    private int sortOrder;

    protected EtfMemberEntity() {
    }

    public EtfMemberEntity(Long categoryId, Long etfId, int sortOrder) {
        this.categoryId = categoryId;
        this.etfId = etfId;
        this.sortOrder = sortOrder;
    }

    public Long getCategoryId() { return categoryId; }
    public Long getEtfId() { return etfId; }
    public int getSortOrder() { return sortOrder; }
    public void setSortOrder(int sortOrder) { this.sortOrder = sortOrder; }
}
