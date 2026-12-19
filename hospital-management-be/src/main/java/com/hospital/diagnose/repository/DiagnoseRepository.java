package com.hospital.diagnose.repository;

import com.hospital.diagnose.entity.Diagnose;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;

@Repository
public interface DiagnoseRepository extends JpaRepository<Diagnose,Long>, JpaSpecificationExecutor<Diagnose> {

}
