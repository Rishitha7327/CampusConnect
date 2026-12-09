package com.campusconnect.integration;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

interface MysqlMetadataRepository extends JpaRepository<MysqlTableMetadata, String> {

    @Query(value = "SELECT VERSION()", nativeQuery = true)
    String findServerVersion();
}
