package com.hospital.management.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "id_sequences")
public class IdSequence {

    @Id
    @Column(name = "seq_key", length = 64, nullable = false)
    private String seqKey;

    @Column(name = "next_val", nullable = false)
    private Long nextVal = 0L;

    public IdSequence() {}

    public IdSequence(String seqKey, Long nextVal) {
        this.seqKey = seqKey;
        this.nextVal = nextVal;
    }

    public String getSeqKey() {
        return seqKey;
    }

    public void setSeqKey(String seqKey) {
        this.seqKey = seqKey;
    }

    public Long getNextVal() {
        return nextVal;
    }

    public void setNextVal(Long nextVal) {
        this.nextVal = nextVal;
    }
}
