package com.library.demo.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.library.demo.model.Obra;

@Repository
public interface ObraRepository extends JpaRepository<Obra, Long> {
}
