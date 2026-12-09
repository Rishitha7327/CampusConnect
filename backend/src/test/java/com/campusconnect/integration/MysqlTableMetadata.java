package com.campusconnect.integration;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "TABLES", schema = "information_schema")
class MysqlTableMetadata {

    @Id
    @Column(name = "TABLE_NAME")
    private String tableName;
}
